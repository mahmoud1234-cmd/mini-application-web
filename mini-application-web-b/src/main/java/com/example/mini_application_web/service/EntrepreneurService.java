package com.example.mini_application_web.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import com.example.mini_application_web.domain.Entrepreneur;
import com.example.mini_application_web.domain.EntrepreneurRepository;

@Service
public class EntrepreneurService {

    private static final int MAX_NAME_LENGTH = 40;

    private final EntrepreneurRepository repository;

    public EntrepreneurService(EntrepreneurRepository repository) {
        this.repository = repository;
    }

    public Entrepreneur create(String rawName, BigDecimal start, BigDecimal mid, BigDecimal end) {
        String name = validate(rawName, start, mid, end, null);
        return repository.create(name, start, mid, end);
    }

    public Entrepreneur update(long id, String rawName, BigDecimal start, BigDecimal mid, BigDecimal end) {
        String name = validate(rawName, start, mid, end, id);
        Entrepreneur updated = new Entrepreneur(id, name, start, mid, end);
        if (!repository.update(updated)) {
            throw new EntrepreneurNotFoundException();
        }
        return updated;
    }

    public void delete(long id) {
        if (!repository.delete(id)) {
            throw new EntrepreneurNotFoundException();
        }
    }

    private String validate(String rawName, BigDecimal start, BigDecimal mid, BigDecimal end, Long id) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            throw new InvalidEntrepreneurException("Le nom est obligatoire.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidEntrepreneurException("Le nom ne doit pas dépasser " + MAX_NAME_LENGTH + " caractères.");
        }
        if (start == null && mid == null && end == null) {
            throw new InvalidEntrepreneurException("Renseignez au moins un chiffre d'affaires.");
        }
        for (BigDecimal amount : new BigDecimal[] { start, mid, end }) {
            if (amount != null && amount.signum() < 0) {
                throw new InvalidEntrepreneurException("Un chiffre d'affaires ne peut pas être négatif.");
            }
        }
        if (repository.nameTakenByOther(name, id)) {
            throw new DuplicateEntrepreneurException("Un entrepreneur nommé « " + name + " » existe déjà.");
        }
        return name;
    }
}
