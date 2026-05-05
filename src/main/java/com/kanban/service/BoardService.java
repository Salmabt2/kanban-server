package com.kanban.service;

import com.google.gson.JsonObject;
import com.kanban.handler.RequestHandler;
import com.kanban.model.Board;
import com.kanban.model.BoardColumn;
import com.kanban.model.User;
import com.kanban.server.ClientHandler;
import com.kanban.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.time.LocalDateTime;
import java.util.List;

public class BoardService {

    public String createBoard(JsonObject data, ClientHandler client) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            // Créer le board
            Board board = new Board();
            board.setTitle(data.get("title").getAsString());
            board.setDescription(data.get("description").getAsString());
            board.setThemeColor(data.get("themeColor").getAsString());
            board.setVisibility(Board.Visibility.valueOf(data.get("visibility").getAsString()));
            board.setCreatedBy(client.getUserId());
            board.setCreatedAt(LocalDateTime.now());

            session.persist(board);
            session.flush();

            // Créer les 4 colonnes par défaut
            String[] defaultColumns = {"À faire", "En cours", "En révision", "Terminé"};
            for (int i = 0; i < defaultColumns.length; i++) {
                BoardColumn column = new BoardColumn();
                column.setBoardId(board.getId());
                column.setName(defaultColumns[i]);
                column.setPosition(i);
                column.setWipLimit(0);
                session.persist(column);
            }

            transaction.commit();

            System.out.println("✅ Board créé : " + board.getTitle());
            return RequestHandler.success("Board créé avec succès", board);

        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println("❌ Erreur création board : " + e.getMessage());
            return RequestHandler.error("Erreur création board : " + e.getMessage());
        }
    }

    public String getBoards(ClientHandler client) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            List<Board> boards = session.createQuery(
                            "FROM Board WHERE createdBy = :userId", Board.class)
                    .setParameter("userId", client.getUserId())
                    .list();

            return RequestHandler.success("Boards récupérés", boards);

        } catch (Exception e) {
            System.err.println("❌ Erreur récupération boards : " + e.getMessage());
            return RequestHandler.error("Erreur récupération boards : " + e.getMessage());
        }
    }

    public String inviteMember(JsonObject data, ClientHandler client) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            String email = data.get("email").getAsString();
            int boardId = data.get("boardId").getAsInt();

            // Vérifier que l'utilisateur existe
            User user = session.createQuery("FROM User WHERE email = :email", User.class)
                    .setParameter("email", email)
                    .uniqueResult();

            if (user == null) {
                return RequestHandler.error("Utilisateur introuvable");
            }

            transaction.commit();

            System.out.println("✅ Membre invité : " + email);
            return RequestHandler.success("Membre invité avec succès", user);

        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println("❌ Erreur invitation : " + e.getMessage());
            return RequestHandler.error("Erreur invitation : " + e.getMessage());
        }
    }
}