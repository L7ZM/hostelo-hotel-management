package com.udev.hotel.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.introspect.TypeResolutionContext.Empty;
import com.udev.hotel.config.security.AuthoritiesConstants;
import com.udev.hotel.config.security.SecurityUtils;
import com.udev.hotel.controller.exceptionHandler.EmailAlreadyUsedException;
import com.udev.hotel.domain.entity.Role;
import com.udev.hotel.domain.entity.ServiceAdditionnel;
import com.udev.hotel.domain.entity.User;
import com.udev.hotel.domain.repository.RoleRepository;
import com.udev.hotel.domain.repository.ServiceAdditionnelRepository;
import com.udev.hotel.domain.repository.UserRepository;
import com.udev.hotel.service.dto.UserDTO;

@Service
public class AdminService {
	private final Logger log = LoggerFactory.getLogger(AdminService.class);

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	@Autowired
	private ServiceAdditionnelRepository serviceAddRepo;

	@Autowired
	public AdminService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
	}
	
	private String encodePassword(String password) {
        if (password == null || password.length() < 8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Invalid password length");
        return passwordEncoder.encode(password);
    }

    public User createUser(UserDTO userDTO) {
		User user = new User();
		user.setEmail(userDTO.getEmail());
		user.setPrenom(userDTO.getPrenom());
		user.setNom(userDTO.getNom());
		user.setAdresse(userDTO.getAdresse());
		user.setDateNaissance(userDTO.getDateNaissance());
		user.setTelephone(userDTO.getTelephone());
		if (userDTO.getAuthorities() != null && !userDTO.getAuthorities().isEmpty()) {
			Set<Role> authorities = userDTO.getAuthorities().stream()
					.map(roleName -> roleRepository.findByName(roleName)
							.orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName)))
					.collect(Collectors.toSet());
			user.setRoles(authorities);
		} else {
            throw new IllegalArgumentException("At least one role is required");
        }

		String encryptedPassword = encodePassword(userDTO.getPassword());
		user.setPassword(encryptedPassword);
		userRepository.save(user);
		return user;
	}
	
	public User registerUser(UserDTO userDTO, String password) {

		User newUser = new User();
		Role authority = roleRepository.findByName(AuthoritiesConstants.USER)
				.orElseThrow(() -> new IllegalArgumentException("Role not found: " + AuthoritiesConstants.USER));

		Set<Role> authorities = new HashSet<>();
		String encryptedPassword = encodePassword(password);
		newUser.setEmail(userDTO.getEmail());
		newUser.setPassword(encryptedPassword);
		newUser.setPrenom(userDTO.getPrenom());
		newUser.setNom(userDTO.getNom());
		newUser.setAdresse(userDTO.getAdresse());
		newUser.setDateNaissance(userDTO.getDateNaissance());
		newUser.setTelephone(userDTO.getTelephone());
		newUser.setEmail(userDTO.getEmail());
		authorities.add(authority);
		newUser.setRoles(authorities);
		userRepository.save(newUser);
		return newUser;
	}
	
	/**
	 * @return a list of all the authorities
	 */
	public List<String> getAuthorities() {
		return roleRepository.findAll().stream().map(Role::getName).collect(Collectors.toList());
	}
	
	public List<User> allUsers() {
		List<User> users = new ArrayList<>();

		userRepository.findAll().forEach(users::add);

		return users;
	}
	
	/**
	 * Update all information for a specific user, and return the modified user.
	 *
	 * @param userDTO user to update
	 * @return updated user
	 */
	public Optional<UserDTO> updateUser(UserDTO userDTO) {
        return userRepository.findById(userDTO.getId())
		        .map(user -> {
		            user.setEmail(userDTO.getEmail().toLowerCase());
		            user.setPrenom(userDTO.getPrenom());
		            user.setNom(userDTO.getNom());
		            user.setAdresse(userDTO.getAdresse());
		            user.setTelephone(userDTO.getTelephone());
		            user.setDateNaissance(userDTO.getDateNaissance());
		            if (userDTO.getPassword() != null && !userDTO.getPassword().isBlank()) {
                        user.setPassword(encodePassword(userDTO.getPassword()));
                    }
                    Set<Role> authorities = userDTO.getAuthorities().stream()
		                .map(roleRepository::findByName)
		                .filter(Optional::isPresent)
		                .map(Optional::get)
		                .collect(Collectors.toSet());
		            if (authorities.isEmpty()) throw new IllegalArgumentException("At least one role is required");
                    user.setRoles(authorities);
		            userRepository.save(user);
		            return new UserDTO(user);
		        });
	}
	
	/**
	 * Update basic information (first name, last name, email ..) for the current
	 * user.
	 *
	 * @param prenom        first name of user
	 * @param nom           last name of user
	 * @param email         email id of user
	 * @param adresse       language key
	 * @param telephone     of user
	 * @param dateNaissance of user
	 * 
	 */
	public void updateUser(String prenom, String nom, String email, String password, String adresse, String telephone,
			LocalDate dateNaissance) {

		SecurityUtils.getCurrentUserLogin().flatMap(userRepository::findByEmail).ifPresent(user -> {
			if (prenom != null) {
				user.setPrenom(prenom);
			}
			if (nom != null) {
				user.setNom(nom);
			}
			if (email != null) {
				Optional<User> existingUserByEmail = userRepository.findByEmail(email);
				if (existingUserByEmail.isPresent()) {
					throw new EmailAlreadyUsedException();
				} else {

					user.setEmail(email.toLowerCase());
				}
			}
			if (password != null && !password.isBlank()) {
				String encryptedPassword = encodePassword(password);
				user.setPassword(encryptedPassword);
			}
			if (adresse != null) {
				user.setAdresse(adresse);
			}
			if (telephone != null) {
				user.setTelephone(telephone);
			}
			if (dateNaissance != null) {
				user.setDateNaissance(dateNaissance);
			}


			userRepository.save(user);

		});
	}
	
	public ServiceAdditionnel addOrUpdateServiceAdditionnel(Long id, String nomService, String description, Double prix) {
	    if (nomService == null || description == null || prix == null) {
	        throw new IllegalArgumentException("NomService, Description, and Prix cannot be null");
	    }
        var existing = serviceAddRepo.findByNomService(nomService);
        if (existing != null && !existing.getId().equals(id)) throw new IllegalStateException("Duplicate service");
        var serviceAdditionnel = id == null ? new ServiceAdditionnel() :
                serviceAddRepo.findById(id).orElseThrow(jakarta.persistence.EntityNotFoundException::new);
        serviceAdditionnel.setNomService(nomService);
        serviceAdditionnel.setDescription(description);
        serviceAdditionnel.setPrix(prix);
	    return serviceAddRepo.save(serviceAdditionnel);
	}
	
	public void deleteServiceAdditionnel(Long id) {
		serviceAddRepo.deleteById(id);
	}
	
	public List<ServiceAdditionnel> getAllService(){
		return serviceAddRepo.findAll();
	}
	
	public void deleteUser(String email) {
		userRepository.findByEmail(email).ifPresent(user -> {
			userRepository.delete(user);
		});
	}

}
