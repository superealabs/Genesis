package org.example.siteback.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Durées et limites de la connexion admin (t_parametrage_duree).
 * code : DUREE_CODE, DUREE_SESSION, DELAI_RENVOI, ESSAIS_MAX
 * unite : SECONDES, MINUTES, HEURES (durées) ou NOMBRE (ESSAIS_MAX)
 */
@Setter
@Getter
@Entity
@Table(name="t_parametrage_duree")
public class TParametrageDuree {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@Column(name="code", unique = true, nullable = false)
	private String code;
	@Column(name="libelle", nullable = false)
	private String libelle;
	@Column(name="valeur", nullable = false)
	private Integer valeur;
	@Column(name="unite", nullable = false)
	private String unite;
}
