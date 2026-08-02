package com.gustavo.aestheticsapi.service;

import com.gustavo.aestheticsapi.domain.entity.Establishment;
import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.dto.EstablishmentRequestDTO;
import com.gustavo.aestheticsapi.dto.EstablishmentResponseDTO;
import com.gustavo.aestheticsapi.dto.PublicEstablishmentResponseDTO;
import com.gustavo.aestheticsapi.dto.UserResponseDTO;
import com.gustavo.aestheticsapi.exception.ConflictException;
import com.gustavo.aestheticsapi.exception.ResourceNotFoundException;
import com.gustavo.aestheticsapi.repository.EstablishmentRepository;
import com.gustavo.aestheticsapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EstablishmentService {

    private final EstablishmentRepository establishmentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public EstablishmentResponseDTO createWithOwner(EstablishmentRequestDTO request) {
        if (establishmentRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Já existe um estabelecimento com o slug: " + request.slug());
        }

        Establishment establishment = new Establishment();
        establishment.setName(request.name());
        establishment.setSlug(request.slug());
        establishment.setOwnerEmail(request.ownerEmail());
        establishment.setActive(true);

        Establishment savedEstablishment = establishmentRepository.save(establishment);

        User owner = new User();
        owner.setName(request.name());
        owner.setEmail(request.ownerEmail());
        owner.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        owner.setRole(UserRole.OWNER);
        owner.setFirstAccess(true);
        owner.setEstablishment(savedEstablishment);
        userRepository.save(owner);

        return new EstablishmentResponseDTO(
                savedEstablishment.getId(),
                savedEstablishment.getName(),
                savedEstablishment.getSlug(),
                savedEstablishment.getOwnerEmail(),
                savedEstablishment.getActive()
        );
    }

    public EstablishmentResponseDTO create(EstablishmentRequestDTO request) {

        if (establishmentRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Já existe um estabelecimento com o slug: " + request.slug());
        }

        Establishment establishment = new Establishment();
        establishment.setName(request.name());
        establishment.setSlug(request.slug());
        establishment.setOwnerEmail(request.ownerEmail());
        establishment.setActive(true);

        Establishment savedEstablishment = establishmentRepository.save(establishment);
        return new EstablishmentResponseDTO(
                savedEstablishment.getId(),
                savedEstablishment.getName(),
                savedEstablishment.getSlug(),
                savedEstablishment.getOwnerEmail(),
                savedEstablishment.getActive()
        );
    }

    public EstablishmentResponseDTO findById(Long id) {
        Establishment establishment = establishmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estabelecimento não encontrado com id: " + id));

        return new EstablishmentResponseDTO(
                establishment.getId(),
                establishment.getName(),
                establishment.getSlug(),
                establishment.getOwnerEmail(),
                establishment.getActive()
        );
    }

    public List<EstablishmentResponseDTO> findAll() {

        List<Establishment> establishments = establishmentRepository.findAll();

        return establishments.stream()
                .map(est -> new EstablishmentResponseDTO(
                        est.getId(),
                        est.getName(),
                        est.getSlug(),
                        est.getOwnerEmail(),
                        est.getActive()
                ))
                .toList();
    }

    public EstablishmentResponseDTO update(Long id, EstablishmentRequestDTO request) {

        Establishment establishment = establishmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estabelecimento não encontrado com id: " + id));

        establishment.setName(request.name());
        establishment.setSlug(request.slug());
        establishment.setOwnerEmail(request.ownerEmail());

        Establishment updatedEstablishment = establishmentRepository.save(establishment);
        return new EstablishmentResponseDTO(
                updatedEstablishment.getId(),
                updatedEstablishment.getName(),
                updatedEstablishment.getSlug(),
                updatedEstablishment.getOwnerEmail(),
                updatedEstablishment.getActive()
        );
    }

    public Establishment findBySlug(String slug) {
        return establishmentRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Estabelecimento não encontrado com slug: " + slug));
    }

    public PublicEstablishmentResponseDTO findPublicBySlug(String slug) {
        Establishment establishment = findBySlug(slug);
        return new PublicEstablishmentResponseDTO(
                establishment.getId(),
                establishment.getName(),
                establishment.getSlug()
        );
    }
}
