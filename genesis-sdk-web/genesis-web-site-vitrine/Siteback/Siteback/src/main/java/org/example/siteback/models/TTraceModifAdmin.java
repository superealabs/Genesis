package org.example.siteback.models;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Historique des modifications faites depuis l'administration */
@Setter
@Getter
@Entity
@Table(name="t_trace_modif_admin")
public class TTraceModifAdmin {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@ManyToOne
	@JoinColumn(name="admin_id")
	private TAdmin admin;
	@Column(name="date", nullable = false)
	private LocalDateTime date;
	/** Table modifiée : t_content ou t_equipe (aussi t_navbar, t_charte_graphique, t_langue) */
	@Column(name="page_modif", nullable = false)
	private String pageModif;
	/** id de la ligne dans la table page_modif : avec page_modif, on retrouve le contenu ou le membre modifié */
	@Column(name="id_content_or_equipe")
	private Integer idContentOrEquipe;
	@ManyToOne
	@JoinColumn(name="status_id", nullable = false)
	private TStatus status;
	@Column(name="description")
	private String description;
}
