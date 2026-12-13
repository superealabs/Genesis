package org.labs.utils;

import org.labs.genesis.connexion.model.ColumnMetadata;

public class StringUtils {

    public static String removeLastS(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        char lastChar = input.charAt(input.length() - 1);
        if (lastChar == 's' || lastChar == 'S') {
            return input.substring(0, input.length() - 1);
        }

        return input;
    }

    public static String cleanFkVariableName(ColumnMetadata column) {
        if (column == null) return "";

        String rawName = column.getName();
        if (rawName == null || rawName.isEmpty()) return "";

        // Colonne non-FK : on camelCase simplement
        if (!column.isForeign() || column.getType() == null) {
            return toCamelCase(rawName);
        }

        String stripped = stripFkMarkers(rawName);

        // Fallback : si tout a été strippé (rare, ex. colonne nommée "_id"),
        // on retombe sur le nom de la table référencée
        if (stripped.isEmpty()) {
            String table = toCamelCase(column.getType());
            return table.isEmpty() ? toCamelCase(rawName) : table;
        }

        return toCamelCase(stripped);
    }

    /**
     * Supprime les marqueurs FK les plus courants d'un nom de colonne.
     * Gère : id_, fk_, ref_, key_ (préfixes avec underscore)
     *        _id, _fk, _ref, _key  (suffixes avec underscore)
     *        idFoo, fkFoo          (préfixes camelCase/PascalCase)
     *        fooId, fooID, fooFk…  (suffixes camelCase/PascalCase)
     * Ne supprime que si ce qui reste après stripping est non-vide.
     */
    private static String stripFkMarkers(String name) {
        if (name == null) return "";
        String s = name;

        // 1. Préfixes avec underscore : id_, fk_, ref_, key_
        //    (boucle pour les cas enchaînés comme fk_id_client)
        for (int i = 0; i < 3; i++) {
            String prev = s;
            s = s.replaceFirst("(?i)^(id|fk|ref|key)_+", "");
            if (prev.equals(s)) break;
        }

        // 2. Préfixes camelCase : idClient → Client, fkUser → User
        s = s.replaceFirst("^(Id|Fk|Ref|Key)(?=[A-Z])", "");

        // 3. Suffixes avec underscore : _id, _fk, _ref, _key (boucle pour _id_id)
        for (int i = 0; i < 3; i++) {
            String prev = s;
            s = s.replaceFirst("(?i)_+(id|fk|ref|key)$", "");
            if (prev.equals(s)) break;
        }

        // 4. Suffixes camelCase/PascalCase : clientId, clientID, userFk, refKey…
        //    ⚠️ (?<=[a-z0-9]) empêche de matcher "valid" ou "paid" (id minuscule)
        for (int i = 0; i < 3; i++) {
            String prev = s;
            s = s.replaceFirst("(?<=[a-z0-9])(Id|ID|Fk|FK|Ref|REF|Key|KEY)$", "");
            if (prev.equals(s)) break;
        }

        return s;
    }

    public static String minStart(String string) {
        if (string == null || string.isEmpty()) {
            return string;
        }
        return string.substring(0, 1).toLowerCase() + string.substring(1);
    }


    public static  String pluralize(String string) {
        return string+"s";
    }

    public  static String majPluralize(String string) {
        return  pluralize(majStart(string));
    }

    public  static String minPluralize(String string) {
        return pluralize(minStart(string));
    }


    public static String majStart(String input) {
        if (input == null || input.isEmpty()) {
            return input; // Renvoie null ou chaîne vide pour éviter NullPointerException
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1);
    }


    public static String toCamelCase(String string) {
        if (string == null || string.isEmpty()) return string;

        return string.transform(s -> {
            String[] words = s.split("_");
            StringBuilder camelCase = new StringBuilder(words[0].toLowerCase());

            for (int i = 1; i < words.length; i++) {
                camelCase.append(majStart(words[i]));
            }

            return camelCase.toString();
        });
    }

    public static String toSafeCamelCase(String string) {
        if (string == null || string.isBlank()) return "";
        return string.contains("_")
                ? minStart(toCamelCase(string))
                : minStart(string);
    }

    public static String toPascalCase(String string) {
        if (string == null || string.isEmpty()) return string;
        return string.transform(s -> {
            // step 1 : normalizing by inserting separators where there is case change
            s = s.replaceAll("([a-z])([A-Z])", "$1_$2")         // factSales → fact_Sales
                    .replaceAll("([A-Z]+)([A-Z][a-z])", "$1_$2")   // ABCSales → ABC_Sales
                    .replaceAll("[-\\s]+", "_");                   // kebab-case or spaces → snake_case

            // step 2 : everything in min case  (except for separators)
            String[] words = s.toLowerCase().split("_+");

            StringBuilder result = new StringBuilder();
            for (String word : words) {
                result.append(majStart(word));
            }

            return result.toString();
        });
    }


    public static String toKebabCase(String input) {
        if (input == null || input.isEmpty()) return input;

        input = input.replace("_", "-");

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (Character.isUpperCase(c)) {
                if (i > 0 && input.charAt(i - 1) != '-' && !Character.isUpperCase(input.charAt(i - 1))) {
                    result.append("-");
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }




    public static String baseFormat(String s) {
        String newString = s.replace("_", " ");
        StringBuilder newWord = new StringBuilder();

        for (int i = 0; i < newString.length(); i++) {
            char c = newString.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0 && newWord.charAt(newWord.length() - 1) != ' ') {
                    newWord.append(" ");
                }
                newWord.append(Character.toLowerCase(c));
            } else {
                newWord.append(c);
            }
        }

        return newWord.toString().replaceAll("\\s+", " ").trim();
    }

    public static String formatReadable(String s) {
        return majStart(baseFormat(s));
    }

    public static String formatReadableLowerCase(String s) {
        return baseFormat(s).toLowerCase();
    }

    public static String skipEscape(String s ){
        if (s == null) {
            return s;
        }
        return  s.replaceAll(" ","");
    }

    public static String replaceUntilMarker(String input, String marker, String replacement) {
        int index = input.indexOf(marker);
        if (index != -1) {
            return replacement + input.substring(index + marker.length());
        }
        return input;
    }

    public static String correctPattern(String pattern) {
        if (pattern == null) {
            return null;
        }
        StringBuilder corrected = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\\') {
                if (i + 1 < pattern.length() && pattern.charAt(i + 1) == '\\') {
                    corrected.append("\\\\");
                    i++;
                } else {
                    corrected.append("\\\\");
                }
            } else {
                corrected.append(c);
            }
        }
        return corrected.toString();
    }
}
