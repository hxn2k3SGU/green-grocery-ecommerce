package com.taphoa.shop.audit;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.audit.dto.AdminAuditResponse;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service @RequiredArgsConstructor
public class AdminAuditService {
    private final AdminAuditLogRepository repository;
    private final UserRepository userRepository;
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long actorId, String email, String method, String path, int status, String ip) {
        repository.save(AdminAuditLog.builder().actor(actorId == null ? null : userRepository.getReferenceById(actorId))
                .actorEmail(email).httpMethod(method).requestPath(path).responseStatus(status).ipAddress(ip).build());
    }
    @Transactional(readOnly = true)
    public PageResponse<AdminAuditResponse> findAll(int page, int size) {
        return PageResponse.of(repository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(AdminAuditResponse::from));
    }
}
