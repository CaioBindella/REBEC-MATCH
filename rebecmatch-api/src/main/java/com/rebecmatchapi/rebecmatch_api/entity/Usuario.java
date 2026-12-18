package com.rebecmatchapi.rebecmatch_api.entity;

import com.rebecmatchapi.rebecmatch_api.entity.enums.Sexo;
import com.rebecmatchapi.rebecmatch_api.entity.enums.TipoEspecifico;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Data
@Entity
@Table(name = "usuario")
public class Usuario implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(length = 50)
    private String nome;

    @Column(length = 50)
    private String sobrenome;

    @Column(unique = true, length = 50)
    private String login;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false)
    @ToString.Exclude
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipoEspecifico")
    private TipoEspecifico tipoEspecifico;

    @Enumerated(EnumType.STRING)
    private Sexo sexo;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 25)
    private String telefone;

    @Column(length = 8)
    private String cep;

    @Column(length = 255)
    private String endereco;

    @Column(length = 25)
    private String documento;

    private boolean tester = false;

    /**
     * Data da exclusão lógica (soft delete). Enquanto for nula, a conta está ativa; depois de
     * preenchida, a conta não autentica mais e seus dados pessoais já foram anonimizados.
     */
    @Column(name = "excluido_em")
    private LocalDateTime excluidoEm;

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Pesquisador pesquisador;

    @OneToOne(mappedBy = "usuario", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Voluntario voluntario;

    /**
     * As autoridades do Spring Security derivam do perfil persistido em tipo_especifico
     * (ROLE_VOLUNTARIO ou ROLE_PESQUISADOR), usadas nas regras de acesso do SecurityConfig.
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (tipoEspecifico == null) {
            return List.of();
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + tipoEspecifico.name()));
    }

    @Override
    public String getPassword() {
        return senha;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /** Contas excluídas logicamente ficam desabilitadas para o Spring Security. */
    @Override
    public boolean isEnabled() {
        return !isExcluido();
    }

    public boolean isExcluido() {
        return excluidoEm != null;
    }
}
