import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * Rewrites kuromoji-ipadic 0.9.0's tokenInfoDictionary.bin and tokenInfoFeaturesMap.bin so that every
 * entry keeps its costs, part of speech levels 1-2 and reading, while part of speech levels 3-4,
 * conjugation type/form, base form and pronunciation all become "*". Segmentation only reads costs,
 * so tokens and their surface, reading and levels 1-2 stay identical; the file format is unchanged.
 *
 * Dictionary data: mecab-ipadic 2.7.0 via kuromoji-ipadic 0.9.0; see THIRD_PARTY_NOTICES.md for both licenses.
 *
 * Regenerate (JDK 17, from the repo root; the jar is in the Gradle cache or on Maven Central):
 *   java scripts/kuromoji/SlimIpadic.java path/to/kuromoji-ipadic-0.9.0.jar app/src/main/resources/com/yuukifst/orpheus/kuromoji
 */
public class SlimIpadic {
    private static final String PKG = "com/atilika/kuromoji/ipadic/";
    private static final int HEADER = 5 * 4;
    private static final int KEPT_POS_LEVELS = 2;

    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("usage: SlimIpadic <ipadic jar> <out dir>");
        Path out = Path.of(args[1]);
        Files.createDirectories(out);
        byte[] tokenInfo;
        List<String> features;
        List<String> pos;
        try (ZipFile jar = new ZipFile(args[0])) {
            tokenInfo = read(jar, "tokenInfoDictionary.bin");
            features = readStrings(read(jar, "tokenInfoFeaturesMap.bin"));
            pos = readStrings(read(jar, "tokenInfoPartOfSpeechMap.bin"));
        }

        ByteBuffer buf = ByteBuffer.wrap(tokenInfo);
        int count = buf.getInt(4), shorts = buf.getInt(8), posCount = buf.getInt(12), featureCount = buf.getInt(16);
        int entrySize = shorts * 2 + posCount + featureCount * 4;
        if (count * entrySize + HEADER != tokenInfo.length || posCount != 6 || featureCount != 3) {
            throw new IllegalStateException("unexpected tokenInfoDictionary layout");
        }
        int posStar = pos.indexOf("*");
        if (posStar < 0 || posStar > 255) throw new IllegalStateException("no '*' part of speech value");

        List<String> slimFeatures = new ArrayList<>();
        Map<String, Integer> ids = new HashMap<>();
        slimFeatures.add("*");
        ids.put("*", 0);
        for (int e = 0; e < count; e++) {
            int base = HEADER + e * entrySize + shorts * 2;
            for (int p = KEPT_POS_LEVELS; p < posCount; p++) buf.put(base + p, (byte) posStar);
            int f = base + posCount;
            String reading = features.get(buf.getInt(f + 4));
            Integer id = ids.get(reading);
            if (id == null) {
                id = slimFeatures.size();
                ids.put(reading, id);
                slimFeatures.add(reading);
            }
            buf.putInt(f, 0);
            buf.putInt(f + 4, id);
            buf.putInt(f + 8, 0);
        }

        write(out.resolve("tokenInfoDictionary.bin"), tokenInfo);
        write(out.resolve("tokenInfoFeaturesMap.bin"), writeStrings(slimFeatures));
    }

    private static byte[] read(ZipFile jar, String name) throws IOException {
        var entry = jar.getEntry(PKG + name);
        if (entry == null) throw new IOException("missing " + name);
        try (InputStream in = jar.getInputStream(entry)) {
            DataInputStream data = new DataInputStream(in);
            byte[] bytes = new byte[data.readInt()];
            data.readFully(bytes);
            if (in.read() != -1) throw new IOException("trailing data in " + name);
            return bytes;
        }
    }

    private static void write(Path path, byte[] bytes) throws IOException {
        try (OutputStream os = Files.newOutputStream(path); DataOutputStream data = new DataOutputStream(os)) {
            data.writeInt(bytes.length);
            data.write(bytes);
        }
    }

    // Same layout as kuromoji's StringValueMapBuffer: count, address table, then (u16 length, UTF-8) values.
    private static List<String> readStrings(byte[] bytes) {
        ByteBuffer b = ByteBuffer.wrap(bytes);
        int n = b.getInt(0);
        List<String> values = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int address = b.getInt(4 + i * 4);
            values.add(new String(bytes, address + 2, b.getShort(address), StandardCharsets.UTF_8));
        }
        return values;
    }

    private static byte[] writeStrings(List<String> values) {
        List<byte[]> encoded = new ArrayList<>(values.size());
        int size = 4 + values.size() * 4;
        for (String v : values) {
            byte[] e = v.getBytes(StandardCharsets.UTF_8);
            encoded.add(e);
            size += 2 + e.length;
        }
        ByteBuffer b = ByteBuffer.allocate(size);
        b.putInt(values.size());
        int address = 4 + values.size() * 4;
        for (int i = 0; i < values.size(); i++) {
            b.putInt(4 + i * 4, address);
            b.putShort(address, (short) encoded.get(i).length);
            b.put(address + 2, encoded.get(i));
            address += 2 + encoded.get(i).length;
        }
        return b.array();
    }
}
