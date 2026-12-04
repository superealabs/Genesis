package org.example.siteback.controllers;

import java.util.HashMap;

import org.example.siteback.dto.RestResponse;
import org.example.siteback.exception.ResourceNotFoundException;
import org.example.siteback.models.TLangue;
import org.example.siteback.repositories.TLangueRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.example.siteback.utils.WebUtils;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Langues du site (t_langue) : lecture libre, écriture réservée à l'admin (AdminAuthFilter). */
@RestController
@RequestMapping("/tlangues")
@Tag(name = "T langue", description = "Langues des contenus (FR, EN, MLG)")
public class TLangueController {
	private final TLangueRepository repository;

	public TLangueController(TLangueRepository repository) {
		this.repository = repository;
	}

	@GetMapping
	public ResponseEntity<RestResponse<Page<TLangue>>> getAll(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "100") int size,
			@RequestParam(defaultValue = "id,asc") String sortParam) {
		Page<TLangue> langues = repository.findAll(PageRequest.of(page, size, WebUtils.createSortObject(sortParam)));
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "t langue retrieved successfully", langues));
	}

	@GetMapping("/{id}")
	public ResponseEntity<RestResponse<TLangue>> getById(@PathVariable Integer id) {
		TLangue langue = repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("TLangue not found with id : " + id));
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "t langue retrieved successfully", langue));
	}

	@PostMapping
	public ResponseEntity<?> create(@RequestBody @Valid TLangue langue, BindingResult binding) {
		if (binding.hasErrors()) return invalide(binding);
		langue.setId(null);
		langue.setNom(langue.getNom().trim().toUpperCase());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(RestResponse.buildSuccessResponse(HttpStatus.CREATED, "t langue created successfully", repository.save(langue)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody @Valid TLangue langue, BindingResult binding) {
		if (binding.hasErrors()) return invalide(binding);
		if (!repository.existsById(id)) throw new ResourceNotFoundException("TLangue not found with id : " + id);
		langue.setId(id);
		langue.setNom(langue.getNom().trim().toUpperCase());
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "t langue updated successfully", repository.save(langue)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<RestResponse<Void>> delete(@PathVariable Integer id) {
		repository.deleteById(id);
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "t langue deleted successfully", null));
	}

	private static ResponseEntity<RestResponse<HashMap<String, String>>> invalide(BindingResult binding) {
		HashMap<String, String> errors = new HashMap<>();
		binding.getFieldErrors().forEach(e -> errors.put(e.getField(), e.getDefaultMessage()));
		return ResponseEntity.badRequest().body(RestResponse.buildErrorResponse(HttpStatus.BAD_REQUEST, "Validation failed", errors));
	}
}
