package org.example.siteback.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Raccourci clavier qui ouvre l'administration (ex. Ctrl+Shift+G). Jamais renvoyé au navigateur. */
@Setter
@Getter
@Entity
@Table(name="t_acces_admin")
public class TAccesAdmin {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@Column(name="commande", nullable = false)
	private String commande;
}
