package io.applist;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Reads minSdkVersion / targetSdkVersion straight out of an APK's binary
 * AndroidManifest.xml. Needed on Android &lt; 7 where
 * {@code ApplicationInfo.minSdkVersion} does not exist yet.
 *
 * <p>The Android binary XML (AXML) format is: a RES_XML header followed by
 * chunks. We only need the string pool and the START_ELEMENT chunks that carry
 * the {@code <uses-sdk>} attributes.</p>
 */
final class ManifestSdkReader {

    /** Returned in the result array when a value is not declared. */
    static final int NOT_FOUND = 0;

    private static final int TYPE_STRING_POOL = 0x0001;
    private static final int TYPE_START_ELEMENT = 0x0102;
    private static final int FLAG_UTF8 = 0x100;
    private static final int TYPE_INT_DEC = 0x10;
    private static final int TYPE_INT_HEX = 0x11;
    private static final long MAX_MANIFEST_BYTES = 8L << 20;

    private ManifestSdkReader() {
    }

    /**
     * Returns {@code {minSdk, targetSdk}} (0 = not found) or {@code null} if the
     * manifest could not be read.
     */
    static int[] read(String apkPath) {
        if (apkPath == null) {
            return null;
        }
        byte[] data;
        ZipFile zip = null;
        try {
            zip = new ZipFile(new File(apkPath));
            ZipEntry entry = zip.getEntry("AndroidManifest.xml");
            if (entry == null) {
                return null;
            }
            InputStream in = zip.getInputStream(entry);
            ByteArrayOutputStream out = new ByteArrayOutputStream(16 * 1024);
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > MAX_MANIFEST_BYTES) {
                    return null;
                }
                out.write(buf, 0, n);
            }
            in.close();
            data = out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                if (zip != null) {
                    zip.close();
                }
            } catch (Throwable ignored) {
                // ignore
            }
        }
        return parse(data);
    }

    private static int[] parse(byte[] data) {
        try {
            if (data == null || data.length < 8) {
                return null;
            }
            ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            // Top-level chunk must be RES_XML (0x0003).
            if ((buf.getShort(0) & 0xFFFF) != 0x0003) {
                return null;
            }
            String[] strings = null;
            int minSdk = NOT_FOUND;
            int targetSdk = NOT_FOUND;
            int pos = 8;
            while (pos + 8 <= data.length) {
                int type = buf.getShort(pos) & 0xFFFF;
                int headerSize = buf.getShort(pos + 2) & 0xFFFF;
                long sizeL = buf.getInt(pos + 4) & 0xFFFFFFFFL;
                if (sizeL < 8 || pos + sizeL > data.length) {
                    break;
                }
                int size = (int) sizeL;
                if (type == TYPE_STRING_POOL) {
                    strings = readStringPool(buf, pos, headerSize);
                } else if (type == TYPE_START_ELEMENT && strings != null) {
                    // ResXMLTree_node: chunk header (8) + lineNumber (4) + comment (4)
                    int attrExt = pos + 16;
                    if (attrExt + 20 <= pos + size) {
                        int attributeStart = buf.getShort(attrExt + 8) & 0xFFFF;
                        int attributeSize = buf.getShort(attrExt + 10) & 0xFFFF;
                        int attributeCount = buf.getShort(attrExt + 12) & 0xFFFF;
                        if (attributeSize >= 20) {
                            int attrPos = attrExt + attributeStart;
                            for (int i = 0; i < attributeCount; i++) {
                                if (attrPos + 20 > pos + size) {
                                    break;
                                }
                                int nameIdx = buf.getInt(attrPos + 4);
                                String name = stringAt(strings, nameIdx);
                                if ("minSdkVersion".equals(name) || "targetSdkVersion".equals(name)) {
                                    int value = attributeInt(buf, attrPos, strings);
                                    if (value > 0) {
                                        if ("minSdkVersion".equals(name)) {
                                            if (minSdk == NOT_FOUND) {
                                                minSdk = value;
                                            }
                                        } else if (targetSdk == NOT_FOUND) {
                                            targetSdk = value;
                                        }
                                    }
                                }
                                attrPos += attributeSize;
                            }
                        }
                    }
                }
                pos += size;
            }
            if (minSdk == NOT_FOUND && targetSdk == NOT_FOUND) {
                return null;
            }
            return new int[]{minSdk, targetSdk};
        } catch (Throwable t) {
            return null;
        }
    }

    private static String[] readStringPool(ByteBuffer buf, int pos, int headerSize) {
        int stringCount = buf.getInt(pos + 8);
        int flags = buf.getInt(pos + 16);
        int stringsStart = buf.getInt(pos + 20);
        if (stringCount <= 0 || stringCount > 500000 || stringsStart <= 0) {
            return null;
        }
        boolean utf8 = (flags & FLAG_UTF8) != 0;
        String[] out = new String[stringCount];
        int offsets = pos + headerSize;
        for (int i = 0; i < stringCount; i++) {
            int off = buf.getInt(offsets + i * 4);
            if (off < 0) {
                continue;
            }
            int s = pos + stringsStart + off;
            try {
                if (utf8) {
                    // [utf16 length][utf8 length][bytes][0], each length 1-2 bytes
                    int b = buf.get(s) & 0xFF;
                    s++;
                    if ((b & 0x80) != 0) {
                        b = ((b & 0x7F) << 8) | (buf.get(s) & 0xFF);
                        s++;
                    }
                    int byteLen = buf.get(s) & 0xFF;
                    s++;
                    if ((byteLen & 0x80) != 0) {
                        byteLen = ((byteLen & 0x7F) << 8) | (buf.get(s) & 0xFF);
                        s++;
                    }
                    if (byteLen < 0 || byteLen > 64 * 1024) {
                        continue;
                    }
                    byte[] bytes = new byte[byteLen];
                    for (int j = 0; j < byteLen; j++) {
                        bytes[j] = buf.get(s + j);
                    }
                    out[i] = new String(bytes, "UTF-8");
                } else {
                    int len = buf.getShort(s) & 0xFFFF;
                    s += 2;
                    if ((len & 0x8000) != 0) {
                        len = ((len & 0x7FFF) << 16) | (buf.getShort(s) & 0xFFFF);
                        s += 2;
                    }
                    if (len < 0 || len > 64 * 1024) {
                        continue;
                    }
                    char[] chars = new char[len];
                    for (int j = 0; j < len; j++) {
                        chars[j] = buf.getChar(s + j * 2);
                    }
                    out[i] = new String(chars);
                }
            } catch (Throwable t) {
                out[i] = null;
            }
        }
        return out;
    }

    private static String stringAt(String[] strings, int idx) {
        if (strings == null || idx < 0 || idx >= strings.length) {
            return null;
        }
        return strings[idx];
    }

    /** Extracts an integer attribute value (literal string or typed int). */
    private static int attributeInt(ByteBuffer buf, int attrPos, String[] strings) {
        int rawIdx = buf.getInt(attrPos + 8);
        if (rawIdx >= 0 && strings != null && rawIdx < strings.length) {
            String raw = strings[rawIdx];
            if (raw != null) {
                try {
                    String s = raw.trim();
                    if (s.startsWith("0x") || s.startsWith("0X")) {
                        return Integer.parseInt(s.substring(2), 16);
                    }
                    return Integer.parseInt(s);
                } catch (NumberFormatException ignored) {
                    // fall through to the typed value
                }
            }
        }
        int dataType = buf.get(attrPos + 15) & 0xFF;
        if (dataType == TYPE_INT_DEC || dataType == TYPE_INT_HEX) {
            return buf.getInt(attrPos + 16);
        }
        return NOT_FOUND;
    }
}
