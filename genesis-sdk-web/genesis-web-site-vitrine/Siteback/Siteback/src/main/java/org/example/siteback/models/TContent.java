package org.example.siteback.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Setter
@Getter
@Entity
@Table(name="t_content")
public class TContent  {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@Column(name="nom", unique = false, nullable = false)
	@NotNull(message = "Nom cannot be null")
	@Size(max = 150)
	private String nom;
	@Column(name="route", unique = true, nullable = false)
	@NotNull(message = "Route cannot be null")
	@Size(max = 255)
	private String route;
	// Un fichier HTML par langue : { "contents": [ { "langue": "FR", "file": "/upload/navbar/FR/..." } ] }
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name="files", columnDefinition = "jsonb", nullable = false)
	private ContentFiles files = new ContentFiles();
	@Column(name="ordre", unique = false, nullable = false)
	@NotNull(message = "Ordre cannot be null")
	private Integer ordre;
	@ManyToOne
	@JoinColumn(name="navbar_id")
	@NotNull(message = "NavbarId cannot be null")
	private TNavbar navbaridTNavbar;
	

}
