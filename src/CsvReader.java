import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Scanner;

public class CsvReader {
    Scanner reader;
    boolean firstCharacter;

    CsvReader(Reader source) {
        this.reader = new Scanner(source);
        this.reader.useDelimiter("");
        this.firstCharacter = true;
    }

    public String[] readRow() throws IOException {
        ArrayList<String> fields = new ArrayList<>();
        String value = "";
        boolean quoted = false;
        boolean started = false;

        while (reader.hasNext()) {
            String character = reader.next();

            if (firstCharacter) {
                firstCharacter = false;

                if (character.equals("\uFEFF")) {
                    continue;
                }
            }

            started = true;

            if (character.equals("\"")) {
                if (quoted) {
                    if (reader.hasNext("\"")) {
                        reader.next();
                        value = value + "\"";
                    } else {
                        quoted = false;
                    }
                } else if (value.length() == 0) {
                    quoted = true;
                } else {
                    throw new IOException(
                            "Unexpected quote inside an unquoted CSV field");
                }
            } else if (character.equals(",") && !quoted) {
                fields.add(value);
                value = "";
            } else if ((character.equals("\n")
                    || character.equals("\r")) && !quoted) {

                if (character.equals("\r") && reader.hasNext("\n")) {
                    reader.next();
                }

                fields.add(value);
                return makeArray(fields);
            } else {
                value = value + character;
            }
        }

        if (reader.ioException() != null) {
            throw reader.ioException();
        }

        if (quoted) {
            throw new IOException("Unclosed quoted CSV field");
        }

        if (!started) {
            return null;
        } else {
            fields.add(value);
            return makeArray(fields);
        }
    }

    private static String[] makeArray(ArrayList<String> fields) {
        String[] result = new String[fields.size()];

        for (int i = 0; i < fields.size(); i = i + 1) {
            result[i] = fields.get(i);
        }

        return result;
    }

    public static int column(String[] header, String name) {
        String[] names = {name};
        return column(header, names);
    }

    public static int column(String[] header,
                             String first, String second) {
        String[] names = {first, second};
        return column(header, names);
    }

    public static int column(String[] header,
                             String first, String second,
                             String third) {
        String[] names = {first, second, third};
        return column(header, names);
    }

    public static int column(String[] header, String[] names) {
        for (int i = 0; i < header.length; i = i + 1) {
            String normalized = "";

            for (int j = 0; j < header[i].length(); j = j + 1) {
                char letter = header[i].charAt(j);

                if (letter >= 'A' && letter <= 'Z') {
                    letter = (char) (letter + 32);
                }

                if ((letter >= 'a' && letter <= 'z')
                        || (letter >= '0' && letter <= '9')) {
                    normalized = normalized + letter;
                }
            }

            for (int j = 0; j < names.length; j = j + 1) {
                if (normalized.equals(names[j])) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static String field(String[] row, int index) {
        if (index < 0 || index >= row.length) {
            return "";
        } else {
            return row[index].trim();
        }
    }

    public static String escape(String value) {
        String result = "\"";

        for (int i = 0; i < value.length(); i = i + 1) {
            char letter = value.charAt(i);

            if (letter == '"') {
                result = result + "\"\"";
            } else {
                result = result + letter;
            }
        }

        return result + "\"";
    }

    public void close() throws IOException {
        reader.close();

        if (reader.ioException() != null) {
            throw reader.ioException();
        }
    }
}