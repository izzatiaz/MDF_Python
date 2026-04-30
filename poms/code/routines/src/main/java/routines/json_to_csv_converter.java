package routines;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.csv.CsvMapper;
import com.fasterxml.jackson.dataformat.csv.CsvSchema;

import java.io.*;
import java.util.*;

public class json_to_csv_converter {

    public static class Config {
    	public String columnName;
    	public String jsonPath;
    	public boolean isRepeatingNode;

        public Config(String columnName, String jsonPath, boolean isRepeatingNode) {
            this.columnName = columnName;
            this.jsonPath = formatJsonPath(jsonPath);
            this.isRepeatingNode = isRepeatingNode;
        }

        private String formatJsonPath(String path) {
            if (path == null || path.isEmpty()) {
                return "";
            }
            return path.startsWith("/") ? path : "/" + path;
        }
    }

    public static void main(String inputFilePath, String outputFilePath, List<Config> configList) throws IOException {
        //System.out.println("config list: "+configList);
        List<Map<String, String>> extractedData = processJson(inputFilePath, configList);
        //System.out.println("Extracted data: "+extractedData);
        writeCsv(extractedData, configList, outputFilePath);

        //System.out.println("CSV file created successfully: " + outputFilePath);
    }

    private static List<Map<String, String>> processJson(String inputFilePath, List<Config> configList) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        BufferedReader reader = new BufferedReader(new FileReader(inputFilePath));
        String line;
        List<Map<String, String>> results = new ArrayList<>();

        while ((line = reader.readLine()) != null) {
            JsonNode rootNode = mapper.readTree(line);
            //System.out.println("rootnode: "+rootNode);
            results.addAll(extractData(rootNode, configList));
            //System.out.println("result: "+results);
        }
        reader.close();
        return results;
    }

    private static List<Map<String, String>> extractData(JsonNode rootNode, List<Config> configList) {
        List<Map<String, String>> results = new ArrayList<>();
        Map<String, String> nonRepeatingData = new HashMap<>();

        List<Config> repeatingConfigs = new ArrayList<>();
        for (Config config : configList) {
            if (config.isRepeatingNode) {
                repeatingConfigs.add(config);
                //System.out.println("repeatingconfig: "+repeatingConfigs);
            } else {
                JsonNode valueNode = rootNode.at(config.jsonPath);
                //System.out.println("value node: "+valueNode);
                nonRepeatingData.put(config.columnName, valueNode.isMissingNode() ? "" : valueNode.asText());
                //System.out.println("nonRepeatingData: "+nonRepeatingData);
            }
        }

        if (!repeatingConfigs.isEmpty()) {
            String repeatingParentPath = repeatingConfigs.get(0).jsonPath.replaceAll("/[^/]+$", "");
            JsonNode parentNode = rootNode.at(repeatingParentPath);

            if (parentNode.isObject()) {
                for (Iterator<String> it = parentNode.fieldNames(); it.hasNext(); ) {
                    String key = it.next();
                    JsonNode childNode = parentNode.get(key);
                    Map<String, String> row = new HashMap<>(nonRepeatingData);

                    for (Config config : repeatingConfigs) {
                        String childPath = config.jsonPath.replace(repeatingParentPath, "");
                        JsonNode valueNode = childNode.at(childPath);
                        row.put(config.columnName, valueNode.isMissingNode() ? "" : valueNode.asText());
                    }

                    results.add(row);
                }
            }
        } else {
            results.add(nonRepeatingData);
            //System.out.println("results : "+results);
            
        }

        return results;
    }

    private static void writeCsv(List<Map<String, String>> data, List<Config> configList, String outputFilePath) throws IOException {
        CsvSchema.Builder schemaBuilder = CsvSchema.builder();
        for (Config config : configList) {
            schemaBuilder.addColumn(config.columnName);
        }
        CsvSchema schema = schemaBuilder.setUseHeader(true).build();

        // Sanitize data to remove carriage return characters
        List<Map<String, String>> sanitizedData = new ArrayList<>();
        for (Map<String, String> row : data) {
            Map<String, String> sanitizedRow = new HashMap<>();
            for (Map.Entry<String, String> entry : row.entrySet()) {
                // Replace \r with an empty string
            	String sanitizedValue = entry.getValue()
            			.replaceAll("\r\n","\n").replaceAll("\r","\n")
            			.replaceAll("\n"," ").replaceAll("\\s{2,}"," ").trim();
                sanitizedRow.put(entry.getKey(), sanitizedValue);
            }
            sanitizedData.add(sanitizedRow);
        }

        CsvMapper csvMapper = new CsvMapper();
        File csvFile = new File(outputFilePath);
        csvMapper.writer(schema).writeValue(csvFile, sanitizedData);
    }

}