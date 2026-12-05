package com.ecommerce.user.dtos;

import com.ecommerce.user.entities.RoleEntity;
import com.ecommerce.user.entities.UserEntity;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDto {
    private String id;
    private String email;
    private String name;
    private List<String> roles;

    public static UserResponseDto from(UserEntity user) {
        return new UserResponseDto(user.getId().toString(), user.getEmail(), user.getName(),
                user.getRoles().stream().map(RoleEntity::getName).sorted().toList());
    }
}
