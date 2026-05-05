package com.kanban.service;

import com.google.gson.JsonObject;
import com.kanban.handler.RequestHandler;
import com.kanban.model.User;
import com.kanban.server.ClientHandler;
import com.kanban.util.HibernateUtil;
import com.kanban.util.PasswordUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.time.LocalDateTime;

public class UserService {

    public String register(JsonObject data) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            // Vérifier si l'email existe déjà
            String email = data.get("email").getAsString();
            User existing = session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();

            if (existing != null) {
                return RequestHandler.error("Email déjà utilisé");
            }

            // Créer le nouvel utilisateur
            User user = new User();
            user.setFullName(data.get("fullName").getAsString());
            user.setEmail(email);
            user.setPasswordHash(PasswordUtil.hash(data.get("password").getAsString()));
            user.setCreatedAt(LocalDateTime.now());

            session.persist(user);
            transaction.commit();

            System.out.println("✅ Nouvel utilisateur : " + email);
            return RequestHandler.success("Inscription réussie", user);

        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println("❌ Erreur inscription : " + e.getMessage());
            return RequestHandler.error("Erreur inscription : " + e.getMessage());
        }
    }

    public String login(JsonObject data, ClientHandler client) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            String email = data.get("email").getAsString();
            String password = data.get("password").getAsString();

            // Chercher l'utilisateur
            User user = session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();

            if (user == null) {
                return RequestHandler.error("Email ou mot de passe incorrect");
            }

            // Vérifier le mot de passe
            if (!PasswordUtil.verify(password, user.getPasswordHash())) {
                return RequestHandler.error("Email ou mot de passe incorrect");
            }

            // Enregistrer l'utilisateur dans le client
            client.setUserId(user.getId());

            System.out.println("✅ Connexion : " + email);
            return RequestHandler.success("Connexion réussie", user);

        } catch (Exception e) {
            System.err.println("❌ Erreur connexion : " + e.getMessage());
            return RequestHandler.error("Erreur connexion : " + e.getMessage());
        }
    }
}