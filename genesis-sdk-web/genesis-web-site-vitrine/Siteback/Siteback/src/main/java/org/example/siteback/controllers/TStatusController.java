package org.example.siteback.controllers;

import java.util.List;

import org.example.siteback.dto.RestResponse;
import org.example.siteback.models.TStatus;
import org.example.siteback.repositories.TStatusRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;

/** Statuts (t_status), en lecture seule : filtres de l'historique dans l'administration */
@RestController
@RequestMapping("/tstatus")
@Tag(name = "T status", description = "Statuts des connexions et des modifications")
public class TStatusController {
	private final TStatusRepository repository;

	public TStatusController(TStatusRepository repository) {
		this.repository = repository;
	}

	@GetMapping
	public ResponseEntity<RestResponse<List<TStatus>>> getAll() {
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "t status retrieved successfully",
				repository.findAll(Sort.by("id"))));
	}
}
