package app.embeddings;

import java.util.ArrayList;
import java.util.List;

public class Chunker {
    public static final int DEFAULT_CHUNK_WORDS = 300;
    public static final int DEFAULT_OVERLAPPING_WORDS = 30;

    private final int chunkWords;
    private final int overlapwords;

    public Chunker () {
        this(DEFAULT_CHUNK_WORDS, DEFAULT_OVERLAPPING_WORDS);
    }

    public Chunker(int chunkwords, int overlapwords){
        if (chunkwords < 0) {
            throw new IllegalArgumentException("Chunkwords must be > 0");
        }
        if (overlapwords < 0 || overlapwords >= chunkwords){
            throw new IllegalArgumentException("The overlaping words must be > 0 and < chunkwords");
        }
        this.chunkWords = chunkwords;
        this.overlapwords = overlapwords;
    }

    public List<String> split(String text) {
        List<String> chunks = new ArrayList<>();
        if (chunks == null || chunks.isEmpty()) {
            return chunks;
        }

        String[] words = text.trim().split("\\s+");
        int start = 0;
        while (true) {
            int end = Math.min(start + chunkWords, words.length);
            chunks.add(String.join(" ", java.util.Arrays.copyOfRange(words, start, end)));
            if (end == words.length){
                break;
            }
            start = end - overlapwords;
        }
        return chunks;
    }

}
