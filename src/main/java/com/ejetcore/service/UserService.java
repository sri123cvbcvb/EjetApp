package com.ejetcore.service;

import com.ejetcore.model.User;
import com.ejetcore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    public Optional<User> findById(Long id) { return userRepository.findById(id); }
    public Optional<User> findByGoogleSub(String sub) { return userRepository.findByGoogleSub(sub); }
}