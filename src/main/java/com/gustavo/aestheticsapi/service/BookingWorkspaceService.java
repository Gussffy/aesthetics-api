package com.gustavo.aestheticsapi.service;

import com.gustavo.aestheticsapi.domain.entity.*;
import com.gustavo.aestheticsapi.dto.BookingDtos.*;
import com.gustavo.aestheticsapi.exception.AppointmentException;
import com.gustavo.aestheticsapi.exception.ResourceNotFoundException;
import com.gustavo.aestheticsapi.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingWorkspaceService {
    private final EstablishmentRepository establishments;
    private final BranchRepository branches;
    private final AestheticeServiceRepository services;
    private final BranchAestheticServiceRepository links;

    @Transactional(readOnly = true)
    public OwnerSetup settings(User owner) {
        Long id = ownerEstablishment(owner).getId();
        return new OwnerSetup(branches.findByEstablishmentId(id).stream()
                .map(branch -> branchView(branch, false)).sorted(Comparator.comparing(BranchView::name)).toList(),
                services.findByEstablishmentId(id).stream().map(this::serviceView)
                        .sorted(Comparator.comparing(ServiceView::name)).toList());
    }

    @Transactional
    public BranchView saveBranch(User owner, Long id, BranchInput input) {
        Establishment establishment = activeOwnerEstablishment(owner);
        if (!input.opensAt().isBefore(input.closesAt()) || input.opensAt().getSecond() != 0
                || input.closesAt().getSecond() != 0 || input.opensAt().getNano() != 0
                || input.closesAt().getNano() != 0) {
            throw new AppointmentException("Informe um horário de abertura anterior ao fechamento.");
        }
        Branch branch;
        if (id == null) {
            branch = new Branch();
            branch.setEstablishment(establishment);
            String code = UUID.randomUUID().toString();
            branch.setBranchCode(code);
            branch.setSubdomain(code);
        } else {
            branch = ownedBranch(establishment.getId(), id);
        }
        branch.setName(input.name().trim());
        branch.setAddress(input.address().trim());
        branch.setWorkingDays(input.workingDays());
        branch.setOpensAt(input.opensAt());
        branch.setClosesAt(input.closesAt());
        branch.setActive(input.active());
        return branchView(branches.save(branch), false);
    }

    @Transactional
    public ServiceView saveService(User owner, Long id, ServiceInput input) {
        Establishment establishment = activeOwnerEstablishment(owner);
        AestheticService service = id == null ? new AestheticService() : ownedService(establishment.getId(), id);
        service.setEstablishment(establishment);
        service.setName(input.name().trim());
        service.setDescription(input.description());
        service.setCategory(input.category().trim());
        service.setPrice(input.price());
        service.setDurationMinutes(input.durationMinutes());
        service.setActive(input.active());
        return serviceView(services.save(service));
    }

    @Transactional
    public BranchView setLink(User owner, Long branchId, Long serviceId, boolean available) {
        var establishment = activeOwnerEstablishment(owner);
        Branch branch = ownedBranch(establishment.getId(), branchId);
        AestheticService service = ownedService(establishment.getId(), serviceId);
        var link = links.findByBranchIdAndServiceId(branchId, serviceId);
        if (available || link.isPresent()) {
            BranchAestheticService assignment = link.orElseGet(BranchAestheticService::new);
            assignment.setBranch(branch);
            assignment.setService(service);
            assignment.setAvailable(available);
            links.save(assignment);
        }
        return branchView(branch, false);
    }

    @Transactional(readOnly = true)
    public List<PublicStudio> studios() {
        return establishments.findAll().stream().filter(e -> Boolean.TRUE.equals(e.getActive()))
                .map(this::publicView).sorted(Comparator.comparing(PublicStudio::name)).toList();
    }

    @Transactional(readOnly = true)
    public Catalog catalog(String slug) {
        Establishment establishment = establishments.findBySlug(slug).filter(e -> Boolean.TRUE.equals(e.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Estabelecimento indisponível."));
        var available = branches.findByEstablishmentId(establishment.getId()).stream()
                .filter(b -> Boolean.TRUE.equals(b.getActive())).map(b -> branchView(b, true))
                .filter(b -> !b.serviceIds().isEmpty()).sorted(Comparator.comparing(BranchView::name)).toList();
        var serviceList = services.findByEstablishmentIdAndActiveTrue(establishment.getId()).stream()
                .map(this::serviceView).sorted(Comparator.comparing(ServiceView::name)).toList();
        return new Catalog(publicView(establishment), available, serviceList);
    }

    static Establishment ownerEstablishment(User owner) {
        if (owner.getEstablishment() == null) throw new AccessDeniedException("Conta sem estabelecimento vinculado.");
        return owner.getEstablishment();
    }

    private Establishment activeOwnerEstablishment(User owner) {
        Establishment establishment = ownerEstablishment(owner);
        if (!Boolean.TRUE.equals(establishment.getActive())) throw new AccessDeniedException("Estabelecimento inativo.");
        return establishment;
    }

    private Branch ownedBranch(Long establishmentId, Long id) {
        return branches.lockBranch(id).filter(b -> b.getEstablishment().getId().equals(establishmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Unidade não encontrada."));
    }

    private AestheticService ownedService(Long establishmentId, Long id) {
        return services.findById(id).filter(s -> s.getEstablishment().getId().equals(establishmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado."));
    }

    private BranchView branchView(Branch branch, boolean onlyPublic) {
        var serviceIds = links.findByBranchIdAndAvailableTrue(branch.getId()).stream()
                .map(BranchAestheticService::getService)
                .filter(s -> s.getEstablishment().getId().equals(branch.getEstablishment().getId()))
                .filter(s -> !onlyPublic || Boolean.TRUE.equals(s.getActive()))
                .map(AestheticService::getId).toList();
        return new BranchView(branch.getId(), branch.getName(), branch.getAddress(), BookingRules.days(branch),
                BookingRules.opens(branch), BookingRules.closes(branch), Boolean.TRUE.equals(branch.getActive()), serviceIds);
    }

    private ServiceView serviceView(AestheticService service) {
        return new ServiceView(service.getId(), service.getName(), service.getDescription(), service.getCategory(),
                service.getPrice(), service.getDurationMinutes(), Boolean.TRUE.equals(service.getActive()));
    }

    private PublicStudio publicView(Establishment establishment) {
        return new PublicStudio(establishment.getId(), establishment.getName(), establishment.getSlug());
    }
}
