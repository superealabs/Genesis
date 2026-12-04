package org.example.siteback.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** EN_ATTENTE, CONNECTE, DECONNECTE, EXPIRE (connexions) et AJOUT, MODIFICATION, SUPPRESSION (traces) */
@Setter
@Getter
@Entity
@Table(name="t_status")
public class TStatus {
	public static final String EN_ATTENTE = "EN_ATTENTE";
	public static final String CONNECTE = "CONNECTE";
	public static final String DECONNECTE = "DECONNECTE";
	public static final String EXPIRE = "EXPIRE";
	public static final String AJOUT = "AJOUT";
	public static final String MODIFICATION = "MODIFICATION";
	public static final String SUPPRESSION = "SUPPRESSION";

	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@Column(name="nom", unique = true, nullable = false)
	private String nom;
}
