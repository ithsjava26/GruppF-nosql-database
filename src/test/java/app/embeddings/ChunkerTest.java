package app.embeddings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ChunkerTest {

    private static String words(int count) {
        return IntStream.range(0, count).mapToObj(i -> "w" + i).collect(Collectors.joining(" "));
    }

    @Test
    @DisplayName("Blank text gives no chunks")
    void blankTextGivesNoChunks() {
        assertThat(new Chunker().split("  ")).isEmpty();
        assertThat(new Chunker().split(null)).isEmpty();
    }

    @Test
    @DisplayName("Short text gives one chunk")
    void shortTextGivesOneChunk() {
        assertThat(new Chunker().split(words(50))).hasSize(1);
    }

    @Test
    @DisplayName("Long text is split with overlap")
    void longTextIsSplitWithOverlap() {
        List<String> chunks = new Chunker(300,40).split(words(1000));

        assertThat(chunks).hasSize(4);
        for (String chunk : chunks) {
            assertThat(chunk.split(" ").length).isLessThanOrEqualTo(300);
        }

        String[] first = chunks.get(0).split(" ");
        String[] second = chunks.get(1).split(" ");

        for (int i = 0; i < 40; i++) {
            assertThat(second[i]).isEqualTo(first[first.length - 40 + i]);
        }
    }

}