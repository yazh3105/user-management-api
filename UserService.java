package com.example.usermanagement.service;

import com.example.usermanagement.dto.PageResponse;
import com.example.usermanagement.dto.UserRequest;
import com.example.usermanagement.dto.UserResponse;

public interface UserService {

    UserResponse create(UserRequest request);

    UserResponse getById(Long id);

    PageResponse<UserResponse> getAll(String search, int page, int size, String sortBy, String direction);

    UserResponse update(Long id, UserRequest request);

    void delete(Long id);
}
