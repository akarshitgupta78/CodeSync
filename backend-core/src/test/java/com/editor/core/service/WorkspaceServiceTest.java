package com.editor.core.service;

import com.editor.core.dto.CreateWorkspaceRequest;
import com.editor.core.dto.WorkspaceDto;
import com.editor.core.model.jpa.Role;
import com.editor.core.model.jpa.User;
import com.editor.core.model.jpa.Workspace;
import com.editor.core.model.jpa.WorkspaceMember;
import com.editor.core.repository.document.DocumentSnapshotRepository;
import com.editor.core.repository.document.YjsUpdateLogRepository;
import com.editor.core.repository.jpa.UserRepository;
import com.editor.core.repository.jpa.WorkspaceMemberRepository;
import com.editor.core.repository.jpa.WorkspaceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMemberRepository memberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DocumentSnapshotRepository snapshotRepository;
    @Mock
    private YjsUpdateLogRepository updateLogRepository;

    @InjectMocks
    private WorkspaceService workspaceService;

    @Test
    void createWorkspace_generatesSixCharIdAndAssignsAdminRole() {
        User owner = User.builder().id("u-1").username("alice").email("a@b.com").passwordHash("h").build();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(owner));
        when(workspaceRepository.existsById(anyString())).thenReturn(false);
        when(workspaceRepository.save(any(Workspace.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any(WorkspaceMember.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkspaceDto dto = workspaceService.createWorkspace(new CreateWorkspaceRequest("Demo Room"), "alice");

        assertNotNull(dto.getId());
        assertTrue(dto.getId().matches("^[a-z0-9]{6}$"));
        assertEquals("Demo Room", dto.getName());
        assertEquals(Role.ADMIN, dto.getCurrentUserRole());
        assertEquals(1, dto.getMemberCount());
    }

    @Test
    void getWorkspaceById_autoJoinsNonMemberAsEditor() {
        User owner = User.builder().id("u-1").username("alice").build();
        User bob = User.builder().id("u-2").username("bob").build();
        Workspace ws = Workspace.builder().id("abc123").name("Room").owner(owner).build();

        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(workspaceRepository.findById("abc123")).thenReturn(Optional.of(ws));
        when(memberRepository.findByWorkspaceIdAndUserId("abc123", "u-2")).thenReturn(Optional.empty());

        WorkspaceDto dto = workspaceService.getWorkspaceById("abc123", "bob");

        assertEquals(Role.EDITOR, dto.getCurrentUserRole());
        verify(memberRepository).save(argThat(m -> m.getRole() == Role.EDITOR && "u-2".equals(m.getUser().getId())));
    }

    @Test
    void deleteWorkspace_nonAdminRejected_adminPurgesMongoAndPostgres() {
        User owner = User.builder().id("u-1").username("alice").build();
        User bob = User.builder().id("u-2").username("bob").build();
        Workspace ws = Workspace.builder().id("abc123").name("Room").owner(owner).build();
        WorkspaceMember bobMember = WorkspaceMember.builder().workspace(ws).user(bob).role(Role.EDITOR).build();

        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(bob));
        when(workspaceRepository.findById("abc123")).thenReturn(Optional.of(ws));
        when(memberRepository.findByWorkspaceIdAndUserId("abc123", "u-2")).thenReturn(Optional.of(bobMember));

        assertThrows(AccessDeniedException.class, () -> workspaceService.deleteWorkspace("abc123", "bob"));
        verify(snapshotRepository, never()).deleteByWorkspaceId(anyString());

        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(owner));
        workspaceService.deleteWorkspace("abc123", "alice");

        verify(snapshotRepository).deleteByWorkspaceId("abc123");
        verify(updateLogRepository).deleteByWorkspaceId("abc123");
        verify(workspaceRepository).delete(ws);
    }
}
