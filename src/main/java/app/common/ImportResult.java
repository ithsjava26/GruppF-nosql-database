package app.common;

import java.util.List;

public record ImportResult(int imported, int updated, int skipped, int chunks, List<String> errors) {
}
