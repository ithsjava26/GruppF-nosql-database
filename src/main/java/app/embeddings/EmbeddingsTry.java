package app.embeddings;

public class EmbeddingsTry {
    static void main() {
        var client = new EmbeddingsClient();
        var vector = client.getEmbeddings("hello world");
        IO.println("Dimension: " + vector.size());
        IO.println("First number: " + vector.subList(0, 5));
    }
}