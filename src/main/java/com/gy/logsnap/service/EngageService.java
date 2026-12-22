package com.gy.logsnap.service;

import com.gy.logsnap.dto.EngageDtos.KudosDto;
import com.gy.logsnap.dto.EngageDtos.KudosRequest;
import com.gy.logsnap.dto.EngageDtos.KudosSummary;
import com.gy.logsnap.dto.EngageDtos.PostDto;
import com.gy.logsnap.dto.PageResponse;
import com.gy.logsnap.entity.Employee;
import com.gy.logsnap.entity.Kudos;
import com.gy.logsnap.entity.Post;
import com.gy.logsnap.exception.BadRequestException;
import com.gy.logsnap.exception.ResourceNotFoundException;
import com.gy.logsnap.repository.KudosRepository;
import com.gy.logsnap.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Social features: company feed and kudos. */
@Service
@RequiredArgsConstructor
public class EngageService {

    private final PostRepository posts;
    private final KudosRepository kudosRepository;
    private final EmployeeService employeeService;

    @Transactional(readOnly = true)
    public PageResponse<PostDto> feed(Long userId, int page, int size) {
        Employee me = employeeService.requireByUserId(userId);
        var result = posts.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PageResponse.of(result.map(p -> toDto(p, me.getId())));
    }

    @Transactional
    public PostDto createPost(Long userId, String content) {
        Employee me = employeeService.requireByUserId(userId);
        Post post = posts.save(Post.builder().author(me).content(content.trim()).build());
        return toDto(post, me.getId());
    }

    /** Likes the post, or removes the like when already liked. */
    @Transactional
    public PostDto toggleLike(Long userId, Long postId) {
        Employee me = employeeService.requireByUserId(userId);
        Post post = posts.findById(postId).orElseThrow(() -> ResourceNotFoundException.of("Post", postId));
        if (!post.getLikedBy().remove(me.getId())) {
            post.getLikedBy().add(me.getId());
        }
        return toDto(post, me.getId());
    }

    @Transactional(readOnly = true)
    public List<KudosDto> recentKudos() {
        return kudosRepository.findTop30ByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public KudosSummary kudosSummary(Long userId) {
        Employee me = employeeService.requireByUserId(userId);
        return new KudosSummary(kudosRepository.countByToEmployeeId(me.getId()),
                kudosRepository.countByFromEmployeeId(me.getId()));
    }

    @Transactional
    public KudosDto sendKudos(Long userId, KudosRequest r) {
        Employee me = employeeService.requireByUserId(userId);
        if (r.toEmployeeId().equals(me.getId())) {
            throw new BadRequestException("You cannot send kudos to yourself");
        }
        Employee to = employeeService.requireById(r.toEmployeeId());
        if (!to.isActive()) {
            throw new BadRequestException("This employee is no longer active");
        }
        return toDto(kudosRepository.save(Kudos.builder().fromEmployee(me).toEmployee(to)
                .badge(r.badge().trim()).message(r.message().trim()).build()));
    }

    private PostDto toDto(Post p, Long viewerId) {
        Employee a = p.getAuthor();
        return new PostDto(p.getId(), a.getId(), a.getFullName(), a.getDesignation(), p.getContent(),
                p.getLikedBy().size(), p.getLikedBy().contains(viewerId), p.getCreatedAt());
    }

    private KudosDto toDto(Kudos k) {
        return new KudosDto(k.getId(), k.getFromEmployee().getId(), k.getFromEmployee().getFullName(),
                k.getToEmployee().getId(), k.getToEmployee().getFullName(), k.getBadge(), k.getMessage(),
                k.getCreatedAt());
    }
}
