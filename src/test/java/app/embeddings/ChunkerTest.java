package app.embeddings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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

}