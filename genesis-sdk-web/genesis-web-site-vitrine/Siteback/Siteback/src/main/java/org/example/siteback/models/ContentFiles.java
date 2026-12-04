package org.example.siteback.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/** Colonne t_content.files (JSONB) : un fichier HTML par langue. */
@Getter
@Setter
public class ContentFiles implements Serializable {
	private List<ContentFile> contents = new ArrayList<>();

	@Getter
	@Setter
	public static class ContentFile implements Serializable {
		private String langue;   // FR, EN, MLG (t_langue.nom)
		private String file;     // /upload/navbar/FR/docs-guide.html
	}
}
