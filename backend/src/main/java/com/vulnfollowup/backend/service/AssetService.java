package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.AssetCreateRequest;
import com.vulnfollowup.backend.dto.AssetResponse;
import com.vulnfollowup.backend.dto.AssetUpdateRequest;
import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.Provider;
import com.vulnfollowup.backend.repository.AssetRepository;
import com.vulnfollowup.backend.repository.ProviderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class AssetService {

    private static final Set<String> VALID_TYPES = Set.of(
            "SERVICIO_WEB", "INFRAESTRUCTURA", "APLICACION", "BASE_DATOS", "ESTACION_TRABAJO", "RED"
    );
    private static final Set<String> VALID_ENVIRONMENTS = Set.of(
            "PRODUCCION", "PREPRODUCCION", "DESARROLLO"
    );
    private static final Set<String> VALID_STATUSES = Set.of("ACTIVO", "INACTIVO");

    private final AssetRepository assetRepository;
    private final ProviderRepository providerRepository;

    public AssetService(AssetRepository assetRepository, ProviderRepository providerRepository) {
        this.assetRepository = assetRepository;
        this.providerRepository = providerRepository;
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> findAll() {
        return assetRepository.findAllByOrderByIdAsc().stream()
                .map(AssetResponse::fromEntity)
                .toList();
    }

    @Transactional
    public AssetResponse create(AssetCreateRequest req) {
        String name = req.nombre().trim();
        String type = req.tipo().trim().toUpperCase();
        String env = req.entorno().trim().toUpperCase();

        validateEnum(type, VALID_TYPES, "Tipo de activo no valido");
        validateEnum(env, VALID_ENVIRONMENTS, "Entorno no valido");

        if (assetRepository.existsByNameIgnoreCaseAndEnvironmentIgnoreCase(name, env)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un activo con ese nombre y entorno");
        }

        Asset asset = new Asset();
        asset.setName(name);
        asset.setType(type);
        asset.setResponsible(req.responsable().trim());
        asset.setEnvironment(env);
        asset.setStatus("ACTIVO");
        asset.setProvider(resolveProvider(req.providerId()));

        return AssetResponse.fromEntity(assetRepository.save(asset));
    }

    @Transactional
    public AssetResponse update(Long id, AssetUpdateRequest req) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Activo no encontrado"));

        String newName = req.nombre() != null && !req.nombre().isBlank() ? req.nombre().trim() : asset.getName();
        String newEnv = req.entorno() != null && !req.entorno().isBlank()
                ? req.entorno().trim().toUpperCase() : asset.getEnvironment();

        validateEnum(newEnv, VALID_ENVIRONMENTS, "Entorno no valido");

        boolean nameOrEnvChanged = !newName.equalsIgnoreCase(asset.getName()) || !newEnv.equalsIgnoreCase(asset.getEnvironment());
        if (nameOrEnvChanged && assetRepository.existsByNameIgnoreCaseAndEnvironmentIgnoreCase(newName, newEnv)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un activo con ese nombre y entorno");
        }

        asset.setName(newName);
        asset.setEnvironment(newEnv);

        if (req.tipo() != null && !req.tipo().isBlank()) {
            String type = req.tipo().trim().toUpperCase();
            validateEnum(type, VALID_TYPES, "Tipo de activo no valido");
            asset.setType(type);
        }
        if (req.responsable() != null && !req.responsable().isBlank()) {
            asset.setResponsible(req.responsable().trim());
        }
        if (req.estado() != null && !req.estado().isBlank()) {
            String status = req.estado().trim().toUpperCase();
            validateEnum(status, VALID_STATUSES, "Estado no valido (usa ACTIVO o INACTIVO)");
            asset.setStatus(status);
        }
        if (req.providerId() != null) {
            asset.setProvider(resolveProvider(req.providerId()));
        }

        return AssetResponse.fromEntity(assetRepository.save(asset));
    }

    private Provider resolveProvider(Long providerId) {
        if (providerId == null) {
            return null;
        }
        return providerRepository.findById(providerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
    }

    private void validateEnum(String value, Set<String> allowed, String message) {
        if (!allowed.contains(value)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }
}