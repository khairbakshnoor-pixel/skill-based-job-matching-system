package jobmatching;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Json {
    private Json() { }

    static Object parse(String text) {
        Parser parser = new Parser(text);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("Unexpected content after JSON value.");
        }
        return value;
    }

    static String stringify(Object value) {
        StringBuilder output = new StringBuilder();
        writeValue(output, value);
        return output.toString();
    }

    private static void writeValue(StringBuilder output, Object value) {
        if (value == null) {
            output.append("null");
        } else if (value instanceof String text) {
            writeString(output, text);
        } else if (value instanceof Number || value instanceof Boolean) {
            output.append(value);
        } else if (value instanceof Map<?, ?> map) {
            output.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) output.append(',');
                first = false;
                writeString(output, String.valueOf(entry.getKey()));
                output.append(':');
                writeValue(output, entry.getValue());
            }
            output.append('}');
        } else if (value instanceof Iterable<?> values) {
            output.append('[');
            boolean first = true;
            for (Object item : values) {
                if (!first) output.append(',');
                first = false;
                writeValue(output, item);
            }
            output.append(']');
        } else {
            throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass().getName());
        }
    }

    private static void writeString(StringBuilder output, String text) {
        output.append('"');
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            switch (character) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                default -> {
                    if (character < 0x20) {
                        output.append(String.format("\\u%04x", (int) character));
                    } else {
                        output.append(character);
                    }
                }
            }
        }
        output.append('"');
    }

    private static final class Parser {
        private final String text;
        private int index;

        private Parser(String text) {
            this.text = text == null ? "" : text;
        }

        private Object readValue() {
            skipWhitespace();
            if (atEnd()) throw error("Expected a JSON value.");
            char next = text.charAt(index);
            if (next == '{') return readObject();
            if (next == '[') return readArray();
            if (next == '"') return readString();
            if (next == 't') return readLiteral("true", Boolean.TRUE);
            if (next == 'f') return readLiteral("false", Boolean.FALSE);
            if (next == 'n') return readLiteral("null", null);
            return readNumber();
        }

        private Map<String, Object> readObject() {
            index++;
            Map<String, Object> object = new LinkedHashMap<>();
            skipWhitespace();
            if (take('}')) return object;
            while (true) {
                skipWhitespace();
                if (atEnd() || text.charAt(index) != '"') throw error("Expected an object key.");
                String key = readString();
                skipWhitespace();
                expect(':');
                if (object.containsKey(key)) throw error("Duplicate object key: " + key);
                object.put(key, readValue());
                skipWhitespace();
                if (take('}')) return object;
                expect(',');
            }
        }

        private List<Object> readArray() {
            index++;
            List<Object> array = new ArrayList<>();
            skipWhitespace();
            if (take(']')) return array;
            while (true) {
                array.add(readValue());
                skipWhitespace();
                if (take(']')) return array;
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (!atEnd()) {
                char character = text.charAt(index++);
                if (character == '"') return result.toString();
                if (character == '\\') {
                    if (atEnd()) throw error("Unfinished escape sequence.");
                    char escaped = text.charAt(index++);
                    switch (escaped) {
                        case '"', '\\', '/' -> result.append(escaped);
                        case 'b' -> result.append('\b');
                        case 'f' -> result.append('\f');
                        case 'n' -> result.append('\n');
                        case 'r' -> result.append('\r');
                        case 't' -> result.append('\t');
                        case 'u' -> result.append(readUnicodeEscape());
                        default -> throw error("Invalid escape sequence.");
                    }
                } else {
                    if (character < 0x20) throw error("Control characters must be escaped.");
                    result.append(character);
                }
            }
            throw error("Unterminated string.");
        }

        private char readUnicodeEscape() {
            if (index + 4 > text.length()) throw error("Incomplete Unicode escape.");
            try {
                char value = (char) Integer.parseInt(text.substring(index, index + 4), 16);
                index += 4;
                return value;
            } catch (NumberFormatException exception) {
                throw error("Invalid Unicode escape.");
            }
        }

        private Object readNumber() {
            int start = index;
            take('-');
            if (take('0')) {
                if (!atEnd() && Character.isDigit(text.charAt(index))) throw error("Leading zero in number.");
            } else {
                int integerStart = index;
                while (!atEnd() && Character.isDigit(text.charAt(index))) index++;
                if (integerStart == index) throw error("Invalid number.");
            }
            if (take('.')) {
                int decimalStart = index;
                while (!atEnd() && Character.isDigit(text.charAt(index))) index++;
                if (decimalStart == index) throw error("Invalid number.");
            }
            if (take('e') || take('E')) {
                if (!take('+')) take('-');
                int exponentStart = index;
                while (!atEnd() && Character.isDigit(text.charAt(index))) index++;
                if (exponentStart == index) throw error("Invalid number.");
            }
            if (start == index) throw error("Invalid JSON value.");
            try {
                return Double.parseDouble(text.substring(start, index));
            } catch (NumberFormatException exception) {
                throw error("Invalid number.");
            }
        }

        private Object readLiteral(String literal, Object value) {
            if (!text.startsWith(literal, index)) throw error("Invalid JSON literal.");
            index += literal.length();
            return value;
        }

        private void expect(char expected) {
            skipWhitespace();
            if (!take(expected)) throw error("Expected '" + expected + "'.");
        }

        private boolean take(char expected) {
            if (!atEnd() && text.charAt(index) == expected) {
                index++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (!atEnd() && Character.isWhitespace(text.charAt(index))) index++;
        }

        private boolean atEnd() {
            return index >= text.length();
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " At character " + index + ".");
        }
    }
}
