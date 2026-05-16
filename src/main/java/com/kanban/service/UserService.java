package com.kanban.service;

import com.google.gson.JsonObject;
import com.kanban.handler.RequestHandler;
import com.kanban.model.User;
import com.kanban.server.ClientHandler;
import com.kanban.server.SessionManager;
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

            String email = data.get("email").getAsString();
            User existing = session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();

            if (existing != null) {
                return RequestHandler.error("Email déjà utilisé");
            }

            User user = new User();
            user.setFullName(data.get("fullName").getAsString());
            user.setEmail(email);
            user.setPasswordHash(PasswordUtil.hash(data.get("password").getAsString()));
            user.setCreatedAt(LocalDateTime.now());

            session.persist(user);
            transaction.commit();

            System.out.println("✅ Nouvel utilisateur : " + email);
            return RequestHandler.success("Inscription réussie", user);

        }catch (Exception e) {
        if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur inscription : " + e.getMessage());
            return RequestHandler.error("Erreur inscription : " + e.getMessage());
        }
    }

    public String login(JsonObject data, ClientHandler client) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            String email = data.get("email").getAsString();
            String password = data.get("password").getAsString();

            User user = session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();

            if (user == null) {
                return RequestHandler.error("Email ou mot de passe incorrect");
            }

            if (!PasswordUtil.verify(password, user.getPasswordHash())) {
                return RequestHandler.error("Email ou mot de passe incorrect");
            }

            // ✅ Login réussi — enregistrer la session
            client.setUserId(user.getId());
            SessionManager.addSession(user.getId(), client);

// ✅ Réponse SANS le mot de passe
            JsonObject userData = new JsonObject();
            userData.addProperty("id", user.getId());
            userData.addProperty("fullName", user.getFullName());
            userData.addProperty("email", user.getEmail());
            userData.addProperty("createdAt", user.getCreatedAt().toString());

            System.out.println("✅ Connexion : " + user.getEmail());
            return RequestHandler.success("Connexion réussie", userData);

        } catch (Exception e) {
            System.err.println("❌ Erreur connexion : " + e.getMessage());
            return RequestHandler.error("Erreur connexion : " + e.getMessage());
        }
    }
}