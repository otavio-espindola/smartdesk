package com.smartdesk.users;

import com.smartdesk.audit.AuditService;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.common.api.PageResponse;
import com.smartdesk.users.UserDtos.CreateUserRequest;
import com.smartdesk.users.UserDtos.UpdateUserRequest;
import com.smartdesk.users.UserDtos.UserResponse;
import com.smartdesk.users.UserDtos.UserUpdateResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;
    private final UserTicketReleasePort ticketRelease;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository users, UserTicketReleasePort ticketRelease,
                       PasswordEncoder passwordEncoder, AuditService auditService) {
        this.users = users;
        this.ticketRelease = ticketRelease;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public PageResponse<UserResponse> list(String search, Role role, Boolean active, Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<User> spec = (root, query, cb) -> cb.conjunction();
        if (search != null && !search.isBlank()) {
            String like = "%" + search.trim().toLowerCase(java.util.Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), like),
                    cb.like(cb.lower(root.get("email")), like)));
        }
        if (role != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("role"), role));
        }
        if (active != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("active"), active));
        }
        return PageResponse.from(users.findAll(spec, pageable), UserResponse::from);
    }

    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Usuário não encontrado"));
    }

    @Transactional
    public UserResponse create(AuthUser actor, CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("E-mail já cadastrado");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        users.save(user);
        auditService.log(actor, null, "USUARIO_CRIADO",
                Map.of("userId", user.getId().toString(), "role", user.getRole().name()));
        return UserResponse.from(user);
    }

    @Transactional
    public UserUpdateResponse update(AuthUser actor, UUID id, UpdateUserRequest request) {
        User user = get(id);
        Role oldRole = user.getRole();
        boolean oldActive = user.isActive();
        Role newRole = request.role() == null ? oldRole : request.role();
        boolean newActive = request.active() == null ? oldActive : request.active();

        boolean removesOwnAdminAccess = id.equals(actor.id())
                && (newRole != Role.ADMIN || !newActive);
        if (removesOwnAdminAccess) {
            throw ApiException.conflict(
                    "Você não pode desativar ou remover seu próprio acesso de administrador");
        }

        boolean removesActiveAdmin = oldRole == Role.ADMIN && oldActive
                && (newRole != Role.ADMIN || !newActive);
        if (removesActiveAdmin && users.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw ApiException.conflict("O sistema precisa de pelo menos um administrador ativo");
        }

        boolean losesStaffAccess = user.isStaff() && (!newActive || !isStaffRole(newRole));

        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name().trim());
        }
        user.setRole(newRole);
        user.setActive(newActive);

        int releasedTickets = 0;
        if (losesStaffAccess) {
            releasedTickets = ticketRelease.releaseOpenTickets(
                    id, user.getName(), actor,
                    newActive ? "perfil alterado" : "usuário desativado");
        }

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("userId", user.getId().toString());
        details.put("fromRole", oldRole.name());
        details.put("toRole", newRole.name());
        details.put("fromActive", oldActive);
        details.put("toActive", newActive);
        details.put("releasedTickets", releasedTickets);
        auditService.log(actor, null, "USUARIO_ATUALIZADO", details);

        return new UserUpdateResponse(UserResponse.from(user), releasedTickets);
    }

    private static boolean isStaffRole(Role role) {
        return role == Role.ADMIN || role == Role.ATENDENTE;
    }
}
