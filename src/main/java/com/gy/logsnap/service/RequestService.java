package com.gy.logsnap.service;

import com.gy.logsnap.dto.RequestDtos.Create;
import com.gy.logsnap.dto.RequestDtos.Response;
import com.gy.logsnap.dto.RequestDtos.Update;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.entity.RequestType;
import com.gy.logsnap.entity.ServiceRequest;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Help desk tickets, reimbursements, document requests and feedback. */
@Service
@RequiredArgsConstructor
public class RequestService {

    private final ServiceRequestRepository repository;
    private final EmployeeService employeeService;

    @Transactional
    public Response create(Long userId, Create c) {
        Employee e = employeeService.requireByUserId(userId);
        if (c.type() == RequestType.REIMBURSEMENT && c.amount() == null) {
            throw new BadRequestException("An amount is required for reimbursement claims");
        }
        ServiceRequest r = repository.save(ServiceRequest.builder()
                .employee(e).requestType(c.type())
                .category(c.category() == null || c.category().isBlank() ? null : c.category().trim())
                .subject(c.subject().trim())
                .description(c.description() == null || c.description().isBlank() ? null : c.description().trim())
                .amount(c.amount())
                .status(c.type() == RequestType.FEEDBACK ? RequestStatus.CLOSED : RequestStatus.OPEN)
                .build());
        return toResponse(r);
    }

    @Transactional(readOnly = true)
    public List<Response> mine(Long userId, RequestType type) {
        Employee e = employeeService.requireByUserId(userId);
        return repository.findByEmployeeIdOrderByCreatedAtDesc(e.getId()).stream()
                .filter(r -> type == null || r.getRequestType() == type)
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<Response> listAll(RequestStatus status, RequestType type) {
        List<ServiceRequest> list = status != null
                ? repository.findByStatusOrderByCreatedAtDesc(status)
                : repository.findAllByOrderByCreatedAtDesc();
        return list.stream().filter(r -> type == null || r.getRequestType() == type)
                .map(this::toResponse).toList();
    }

    @Transactional
    public Response update(Long id, Update u) {
        ServiceRequest r = repository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Request", id));
        r.setStatus(u.status());
        r.setResponse(u.response() == null || u.response().isBlank() ? null : u.response().trim());
        return toResponse(r);
    }

    private Response toResponse(ServiceRequest r) {
        return new Response(r.getId(), r.getEmployee().getId(), r.getEmployee().getFullName(), r.getRequestType(),
                r.getCategory(), r.getSubject(), r.getDescription(), r.getAmount(), r.getStatus(),
                r.getResponse(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
