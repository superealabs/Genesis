package org.example.siteback.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Entity
@Table(name="t_admin")
public class TAdmin {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	@Column(name="id", unique = true, nullable = false)
	private Integer id;
	@Column(name="email", unique = true, nullable = false)
	private String email;
	/** Empreinte BCrypt : jamais renvoyée dans le JSON */
	@JsonIgnore
	@Column(name="mdp", nullable = false)
	private String mdp;
}
