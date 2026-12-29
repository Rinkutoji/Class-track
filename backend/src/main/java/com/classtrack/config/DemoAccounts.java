package com.classtrack.config;

import com.classtrack.entity.Student;
import com.classtrack.entity.Teacher;
import com.classtrack.entity.User;
import com.classtrack.entity.enums.Role;
import com.classtrack.repository.StudentRepository;
import com.classtrack.repository.TeacherRepository;
import com.classtrack.repository.UserRepository;
import com.classtrack.validation.PasswordRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Development only (profile "demo"): one teacher and one student so that all three
 * roles can be tried before account management exists. Never enable it for a school.
 */
@Component
@Profile("demo")
public class DemoAccounts implements ApplicationRunner {

    private final UserRepository users;
    private final TeacherRepository teachers;
    private final StudentRepository students;
    private final PasswordEncoder passwords;
    private final String password;

    public DemoAccounts(UserRepository users, TeacherRepository teachers, StudentRepository students,
                        PasswordEncoder passwords, @Value("${DEMO_PASSWORD:}") String password) {
        this.users = users;
        this.teachers = teachers;
        this.students = students;
        this.passwords = passwords;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!PasswordRules.isStrong(password)) {
            throw new IllegalStateException("The demo profile needs DEMO_PASSWORD (8+ characters, letter and digit)");
        }
        if (!users.existsByUsername("teacher1")) {
            Teacher teacher = new Teacher();
            teacher.setUser(account("teacher1", "Demo Teacher", Role.TEACHER));
            teacher.setTeacherCode("T001");
            teachers.save(teacher);
        }
        if (!users.existsByUsername("S001")) {
            Student student = new Student();
            student.setUser(account("S001", "Demo Student", Role.STUDENT));
            student.setStudentCode("S001");
            students.save(student);
        }
    }

    private User account(String username, String fullName, Role role) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwords.encode(password));
        user.setFullName(fullName);
        user.setRole(role);
        user.setMustChangePassword(false);
        return users.save(user);
    }
}
