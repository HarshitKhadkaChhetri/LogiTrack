package com.logistics.service;

import com.logistics.dto.HubDto;
import com.logistics.entity.Hub;
import com.logistics.exception.BusinessRuleException;
import com.logistics.exception.DuplicateResourceException;
import com.logistics.exception.ResourceNotFoundException;
import com.logistics.repository.HubRepository;
import com.logistics.repository.ShipmentRepository;
import com.logistics.repository.TrackingEventRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HubService {

    private final HubRepository hubRepository;
    private final ShipmentRepository shipmentRepository;
    private final TrackingEventRepository trackingEventRepository;

    public HubService(HubRepository hubRepository, ShipmentRepository shipmentRepository,
                      TrackingEventRepository trackingEventRepository) {
        this.hubRepository = hubRepository;
        this.shipmentRepository = shipmentRepository;
        this.trackingEventRepository = trackingEventRepository;
    }

    @Transactional(readOnly = true)
    public List<HubDto.Response> findAll() {
        return hubRepository.findAll(Sort.by("hubId")).stream().map(HubDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public HubDto.Response findById(Long id) {
        return HubDto.Response.from(getEntity(id));
    }

    @Transactional
    public HubDto.Response create(HubDto.Request request) {
        String code = request.hubCode().trim();
        if (hubRepository.existsByHubCode(code)) {
            throw new DuplicateResourceException("Hub code '" + code + "' already exists");
        }
        Hub hub = new Hub();
        apply(hub, request, code);
        return HubDto.Response.from(hubRepository.save(hub));
    }

    @Transactional
    public HubDto.Response update(Long id, HubDto.Request request) {
        Hub hub = getEntity(id);
        String code = request.hubCode().trim();
        if (hubRepository.existsByHubCodeAndHubIdNot(code, id)) {
            throw new DuplicateResourceException("Hub code '" + code + "' already exists");
        }
        apply(hub, request, code);
        return HubDto.Response.from(hubRepository.save(hub));
    }

    @Transactional
    public void delete(Long id) {
        Hub hub = getEntity(id);
        if (shipmentRepository.existsByHub(id) || trackingEventRepository.existsByHubHubId(id)) {
            throw new BusinessRuleException("Hub " + hub.getHubCode()
                    + " cannot be deleted because shipments or tracking events reference it");
        }
        hubRepository.delete(hub);
    }

    private Hub getEntity(Long id) {
        return hubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hub not found with id " + id));
    }

    private void apply(Hub hub, HubDto.Request r, String code) {
        hub.setHubCode(code);
        hub.setHubName(r.hubName().trim());
        hub.setCity(r.city().trim());
        hub.setAddress(r.address().trim());
        hub.setContactNumber(r.contactNumber().trim());
    }
}
