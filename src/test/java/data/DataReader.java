package data;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;

import org.apache.commons.io.FileUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

public class DataReader {
	
	public List<HashMap<String,String>> getJsonDataToHashMap(String filePath) throws IOException {
		// Implement the logic to read JSON data from the specified file path
		// and return it as a Map<String, Object> or any other suitable data structure.
		// This is a placeholder method and should be implemented based on your requirements.
		if (filePath == null || filePath.isEmpty()) {
			throw new IllegalArgumentException("File path cannot be null or empty");
		}
		File file = new File(filePath);
		if (!file.exists()) {
			throw new IOException("File not found: " + filePath);
		}
		if (!filePath.endsWith(".json")) {
			throw new IllegalArgumentException("File must be a JSON file: " + filePath);
		}
		//Read the JSON file content to String
		String jsonCntent= FileUtils.readFileToString(new File(filePath), "UTF-8");
		if (jsonCntent == null || jsonCntent.isEmpty()) {
			throw new IOException("File is empty or could not be read: " + filePath);
		}
		//String to HashMap conversion logic should be implemented here
		// For now, we will just return the JSON content as a string
		System.out.println("JSON Content: " + jsonCntent);
		// You can use a library like Jackson or Gson to convert JSON string to a Map
		// For example, using Jackson:
		 ObjectMapper objectMapper = new ObjectMapper();
		 List<HashMap<String, String>> data = objectMapper.readValue(jsonCntent, 
				objectMapper.getTypeFactory().constructCollectionType(List.class, HashMap.class));
		 if (data == null || data.isEmpty()) {
			 				throw new IOException("Failed to parse JSON data or data is empty: " + filePath);
			}
		 
		System.out.println("Parsed Data: " + data);
		
		 
		return data;
	}

}
