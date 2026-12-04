package org.example.siteback.models;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Une demande de connexion : EN_ATTENTE (email envoyé), CONNECTE (lien cliqué), DECONNECTE ou EXPIRE. */
@Setter
@Getter
@Entity
@Table(name="t_admin_connecte")
public class TAdminConnecte {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@ManyToOne
	@JoinColumn(name="admin_id", nullable = false)
	private TAdmin admin;
	@Column(name="date", nullable = false)
	private LocalDateTime date;
	@ManyToOne
	@JoinColumn(name="status_id", nullable = false)
	private TStatus status;
	/** SHA-256 du jeton du lien envoyé par email */
	@JsonIgnore
	@Column(name="token_confirmation")
	private String tokenConfirmation;
	/** SHA-256 de la clé gardée par le navigateur */
	@JsonIgnore
	@Column(name="token_session")
	private String tokenSession;
	@Column(name="date_expiration", nullable = false)
	private LocalDateTime dateExpiration;
}
