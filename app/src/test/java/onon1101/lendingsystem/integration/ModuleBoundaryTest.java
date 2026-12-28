package onon1101.lendingsystem.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {
    @Test
    void productionSqlAndJavaStayWithinTheirModule() throws IOException {
        var schema = Pattern.compile("\\bapp_(\\w+)\\.", Pattern.CASE_INSENSITIVE);
        var business = Pattern.compile("onon1101\\.lendingsystem\\.(auth|user|item|image|borrower|order)\\.");
        var root = Files.isDirectory(Path.of("app/src")) ? Path.of(".") : Path.of("..");
        for (String module : List.of("auth", "user", "item", "image", "order", "borrower", "platform")) {
            try (var files = Files.walk(root.resolve(module + "/src/main"))) {
                for (var file : files.filter(p -> p.toString().matches(".*\\.(java|sql)")).toList()) {
                    String text = Files.readString(file);
                    for (Pattern rule : List.of(schema, business)) {
                        var matches = rule.matcher(text);
                        while (matches.find()) {
                            assertEquals(module, matches.group(1), file + " references " + matches.group());
                        }
                    }
                }
            }
        }
    }
}
