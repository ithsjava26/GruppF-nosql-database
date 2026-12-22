package app.embeddings;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

class VectorSearchTest {

    @Test
    @DisplayName("identical vector have score one")
    void identicalVectorHaveScoreOne() {
        double score = VectorSearch.similarity(new float[]{1f, 2f, 3f}, new float[]{1f,2f,3f});
        assertEquals(1.0, score, 1e-9);
    }

    @Test
    @DisplayName("Zero vector gives zero")
    void zeroVectorGivesZero() {
        double score = VectorSearch.similarity(new float[]{0f,0f}, new float[]{1f,2f});
        assertEquals(0.0, score, 1e-9);
    }

    @Test
    @DisplayName("Different lenght are rejected")
    void differentLenghtAreRejected() {
        assertThatThrownBy(() -> VectorSearch.similarity(new float[]{1f}, new float[]{1f,2f}))
                .isInstanceOf(IllegalArgumentException.class);
    }

}