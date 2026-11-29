import java.util.List;

/**
 * Unit checks for the settings key scanner. Run from the project folder:
 *   javac --release 11 EventBoard.java
 *   javac --release 11 -cp . -d . tests/SettingsKeysTest.java
 *   java -cp . SettingsKeysTest
 */
public class SettingsKeysTest {
  static int failures = 0;

  static void expect(String name, boolean ok) {
    System.out.println((ok ? "PASS " : "FAIL ") + name);
    if (!ok) failures++;
  }

  public static void main(String[] args) {
    List<String> normal = EventBoard.topLevelKeys("{\"a\":1,\"b\":\"x\",\"c\":{\"a\":2},\"d\":[{\"a\":3}]}");
    expect("normal keys are listed", normal != null && normal.equals(List.of("a", "b", "c", "d")));

    expect("nested duplicate names are allowed",
        EventBoard.topLevelKeys("{\"c\":{\"a\":1,\"a\":2}}") != null);

    expect("repeated top-level key is rejected",
        EventBoard.topLevelKeys("{\"outlookIcsUrl\":\"x\",\"outlookIcsUrl\":\"y\"}") == null);

    expect("escaped key name is rejected",
        EventBoard.topLevelKeys("{\"outlook\\u0049csUrl\":\"x\"}") == null);

    expect("string value containing a colon is not a key",
        EventBoard.topLevelKeys("{\"ticker\":\"a\\\"b\",\"ticker2\":\"c:d\"}") != null);

    expect("unterminated string is rejected", EventBoard.topLevelKeys("{\"a\":\"x}") == null);

    String nested = "{\"rooms\":[{\"name\":\"Hall\",\"outlookIcsUrl\":\"https://evil.example/x\"}],"
        + "\"outlookIcsUrl\":\"https://good.example/feed\"}";
    expect("top-level read ignores nested copy",
        "https://good.example/feed".equals(DakBoard.jsonField(nested, "outlookIcsUrl")));
    expect("nested-only key is not read as top-level",
        DakBoard.jsonField("{\"rooms\":[{\"outlookIcsUrl\":\"https://evil.example/x\"}]}", "outlookIcsUrl") == null);
    expect("top-level put leaves nested copy untouched",
        DakBoard.putJsonStringField("{\"rooms\":[{\"outlookIcsUrl\":\"\"}]}", "outlookIcsUrl", "https://good.example/feed")
            .equals("{\"rooms\":[{\"outlookIcsUrl\":\"\"}],\"outlookIcsUrl\":\"https://good.example/feed\"}"));
    expect("top-level put replaces existing top-level value",
        DakBoard.putJsonStringField(nested, "outlookIcsUrl", "https://new.example/f")
            .endsWith("\"outlookIcsUrl\":\"https://new.example/f\"}"));
    expect("nested outlookIcsUrl is detected", DakBoard.hasNestedSettingName(nested, "outlookIcsUrl"));
    expect("nested escaped name is detected",
        DakBoard.hasNestedSettingName("{\"rooms\":[{\"outlook\\u0049csUrl\":\"x\"}]}", "outlookIcsUrl"));
    expect("top-level outlookIcsUrl is not a nested name",
        !DakBoard.hasNestedSettingName("{\"outlookIcsUrl\":\"https://good.example/feed\"}", "outlookIcsUrl"));
    expect("other nested names are allowed",
        !DakBoard.hasNestedSettingName("{\"rooms\":[{\"name\":\"Hall\"}]}", "outlookIcsUrl"));

    String[] validObjects = {
        "{}", " { } ", "{\"a\":1}", "{\"a\":-1.5e+3,\"b\":0}", "{\"a\":[1,\"x\",{\"b\":null}],\"c\":true}",
        "{\"s\":\"esc \\\" \\\\ \\/ \\n \\u00e9\"}", "{\"c\":{\"a\":1,\"a\":2}}", "\n{\"a\":false}\n"
    };
    for (String json : validObjects) {
      expect("valid object accepted: " + json.trim(), DakBoard.isValidJsonObject(json));
    }

    String[] invalidObjects = {
        "", "{", "{\"a\":1", "{\"a\":}", "{\"a\":1,}", "{\"a\" 1}", "{\"a\":01}", "{}}",
        "{\"a\":1} {\"b\":2}", "{\"a\":\"x}", "[1,2]", "\"text\"", "{\"a\":tru}",
        "{\"a\":\"bad \\x escape\"}", "{\"a\":\"raw\ncontrol\"}", "{\"a\":\"\\u12G4\"}",
        "{\"a\":\"\\u" + (char) 0xFF11 + (char) 0xFF12 + (char) 0xFF13 + (char) 0xFF14 + "\"}",
        "{\"a\":\"\\u" + (char) 0x0661 + (char) 0x0662 + (char) 0x0663 + (char) 0x0664 + "\"}",
        "{\"a\":1 \"b\":2}", "{,}", "{\"a\":[1,]}", "{\"a\":+1}", "{\"a\":.5}"
    };
    for (String json : invalidObjects) {
      expect("invalid object rejected: " + json.replace("\n", "\\n"), !DakBoard.isValidJsonObject(json));
    }

    String fullwidth = "{\"a\":\"\\u" + (char) 0xFF11 + (char) 0xFF12 + (char) 0xFF13 + (char) 0xFF14 + "\"}";
    expect("fullwidth unicode escape rejected", !DakBoard.isValidJsonObject(fullwidth));
    String arabicIndic = "{\"a\":\"\\u" + (char) 0x0661 + (char) 0x0662 + (char) 0x0663 + (char) 0x0664 + "\"}";
    expect("arabic-indic unicode escape rejected", !DakBoard.isValidJsonObject(arabicIndic));

    if (failures > 0) {
      System.out.println(failures + " check(s) failed");
      System.exit(1);
    }
    System.out.println("all checks passed");
  }
}
