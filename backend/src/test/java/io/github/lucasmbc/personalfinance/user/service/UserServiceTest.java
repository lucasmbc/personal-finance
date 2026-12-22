package io.github.lucasmbc.personalfinance.user.service;

import io.github.lucasmbc.personalfinance.category.entity.Category;
import io.github.lucasmbc.personalfinance.category.entity.CategoryType;
import io.github.lucasmbc.personalfinance.category.repository.CategoryRepository;
import io.github.lucasmbc.personalfinance.common.exception.BusinessException;
import io.github.lucasmbc.personalfinance.common.exception.DuplicateResourceException;
import io.github.lucasmbc.personalfinance.user.entity.User;
import io.github.lucasmbc.personalfinance.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private static final String NAME = "John Doe";
    private static final String EMAIL = "john@example.com";
    private static final String PASSWORD = "password123";
    private static final String ENCODED_PASSWORD = "hashed_password";

    @Test
    @DisplayName("Should register user successfully")
    void register_ShouldRegisterUserSuccessfully() {

        // Given
        given(userRepository.existsByEmail(EMAIL))
                .willReturn(false);

        given(passwordEncoder.encode(PASSWORD))
                .willReturn(ENCODED_PASSWORD);

        given(userRepository.save(any(User.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        User result = userService.register(
                NAME, EMAIL, PASSWORD
        );

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getEmail()).isEqualTo(EMAIL);
        assertThat(result.getPassword()).isEqualTo(ENCODED_PASSWORD);
        assertThat(result.getSettings()).isNotNull();

        assertThat(result.getSettings().getCurrency()).isEqualTo("BRL");

        then(userRepository).should()
                .existsByEmail(EMAIL);

        then(passwordEncoder).should()
                .encode(PASSWORD);

        then(userRepository).should()
                .save(any(User.class));

        then(categoryRepository).should()
                .saveAll(anyList());
    }

    @Test
    @DisplayName("Should normalize email when registering user")
    void register_ShouldNormalizeEmail() {

        // Given
        String email = "  JOHN@EXAMPLE.COM  ";
        String normalizedEmail = "john@example.com";

        given(userRepository.existsByEmail(normalizedEmail))
                .willReturn(false);

        given(passwordEncoder.encode(PASSWORD))
                .willReturn(ENCODED_PASSWORD);

        given(userRepository.save(any(User.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        User result = userService.register(
                NAME, email, PASSWORD
        );

        // Then
        assertThat(result.getEmail())
                .isEqualTo(normalizedEmail);

        then(userRepository).should()
                .existsByEmail(normalizedEmail);
    }

    @Test
    @DisplayName("Should create default categories when registering user")
    void register_ShouldCreateDefaultCategories() {

        // Given
        given(userRepository.existsByEmail(EMAIL))
                .willReturn(false);

        given(passwordEncoder.encode(PASSWORD))
                .willReturn(ENCODED_PASSWORD);

        given(userRepository.save(any(User.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<Iterable<Category>> captor = ArgumentCaptor.captor();

        // When
        User result = userService.register(
                NAME, EMAIL, PASSWORD
        );

        // Then
        then(categoryRepository).should()
                .saveAll(captor.capture());

        List<Category> categories = StreamSupport
                .stream(captor.getValue().spliterator(), false)
                .toList();

        assertThat(categories).hasSize(7);

        assertThat(categories)
                .extracting(Category::getName)
                .containsExactlyInAnyOrder(
                        "Alimentação",
                        "Moradia",
                        "Transporte",
                        "Saúde",
                        "Salário",
                        "Freelance",
                        "Investimentos"
                );

        assertThat(categories)
                .filteredOn(category ->
                        category.getType() == CategoryType.EXPENSE)
                .hasSize(4);

        assertThat(categories)
                .filteredOn(category ->
                        category.getType() == CategoryType.INCOME)
                .hasSize(3);

        assertThat(categories)
                .allMatch(category -> category.getUser() == result);
    }

    @Test
    @DisplayName("Should encode password before saving user")
    void register_ShouldEncodePassword() {

        // Given
        given(userRepository.existsByEmail(EMAIL))
                .willReturn(false);

        given(passwordEncoder.encode(PASSWORD))
                .willReturn(ENCODED_PASSWORD);

        given(userRepository.save(any(User.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        // When
        User result = userService.register(
                NAME, EMAIL, PASSWORD
        );

        // Then
        assertThat(result.getPassword())
                .isEqualTo(ENCODED_PASSWORD);

        assertThat(result.getPassword())
                .isNotEqualTo(PASSWORD);
    }

    @Test
    @DisplayName("Should throw exception when email already exists")
    void register_ShouldThrowExceptionWhenEmailAlreadyExists() {

        // Given
        given(userRepository.existsByEmail(EMAIL))
                .willReturn(true);

        // When
        assertThatThrownBy(() ->
                userService.register(NAME, EMAIL, PASSWORD)
        )
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email is already registered.");

        // Then
        then(passwordEncoder).shouldHaveNoInteractions();

        then(userRepository).should(never())
                .save(any(User.class));

        then(categoryRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when name is blank")
    void register_ShouldThrowExceptionWhenNameIsBlank() {

        // When
        assertThatThrownBy(() ->
                userService.register(" ", EMAIL, PASSWORD)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Name is required.");

        // Then
        then(userRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when email is blank")
    void register_ShouldThrowExceptionWhenEmailIsBlank() {

        // When
        assertThatThrownBy(() ->
                userService.register(NAME, " ", PASSWORD)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Email is required.");

        // Then
        then(userRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("Should throw exception when password is blank")
    void register_ShouldThrowExceptionWhenPasswordIsBlank() {

        // When
        assertThatThrownBy(() ->
                userService.register(NAME, EMAIL, " ")
        )
                .isInstanceOf(BusinessException.class)
                .hasMessage("Password is required.");

        // Then
        then(userRepository).shouldHaveNoInteractions();
    }
}