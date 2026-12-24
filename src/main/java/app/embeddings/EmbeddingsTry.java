package app.embeddings;

import java.util.Arrays;

public class EmbeddingsTry {
    static void main() {
        var client = new EmbeddingsClient();
        var vector = client.getEmbeddings("hello world");
        IO.println("Dimension: " + vector.length);
        IO.println("First number: " + Arrays.toString(Arrays.copyOf(vector, 5)));
    }
}