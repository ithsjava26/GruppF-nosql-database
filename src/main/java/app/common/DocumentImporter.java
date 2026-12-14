package app.common;

import java.nio.file.Path;
/*
Imports files. An interface so Person(Cli package) doesn't need to wait for the imports from Person (documents package)
 */
public interface DocumentImporter {
    ImportResult importPath(Path path);
}
