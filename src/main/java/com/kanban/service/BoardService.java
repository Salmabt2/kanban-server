package com.kanban.service;
import com.kanban.model.BoardMember;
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

            Board board = new Board();
            board.setTitle(data.get("title").getAsString());
            board.setDescription(data.get("description").getAsString());
            board.setThemeColor(data.get("themeColor").getAsString());
            board.setVisibility(Board.Visibility.valueOf(data.get("visibility").getAsString()));
            board.setCreatedBy(client.getUserId());
            board.setCreatedAt(LocalDateTime.now());

            session.persist(board);
            session.flush();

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
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur création board : " + e.getMessage());
            return RequestHandler.error("Erreur création board : " + e.getMessage());
        }
    }

    public String getBoards(ClientHandler client) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            // ✅ Récupère les boards créés PAR toi ET les boards où tu es invité
            List<Board> boards = session.createQuery(
                            "FROM Board b WHERE b.createdBy = :userId " +
                                    "OR b.id IN (SELECT bm.boardId FROM BoardMember bm WHERE bm.userId = :userId)",
                            Board.class)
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

            // ✅ Vérifier que le board existe
            Board board = session.get(Board.class, boardId);
            if (board == null) {
                return RequestHandler.error("Board introuvable");
            }

            // ✅ Vérifier que c'est bien TOI le propriétaire
            if (board.getCreatedBy() != client.getUserId()) {
                return RequestHandler.error("Tu n'es pas le propriétaire de ce board");
            }

            // ✅ Dans inviteMember()
            BoardMember member = new BoardMember();
            member.setBoardId(boardId);
            member.setUserId(user.getId());
            member.setRole(BoardMember.Role.MEMBER); // ✅ ajouter cette ligne
            session.persist(member);

            transaction.commit();

            System.out.println("✅ Membre invité : " + email);
            return RequestHandler.success("Membre invité avec succès", user);

        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) transaction.rollback();
            System.err.println("❌ Erreur invitation : " + e.getMessage());
            return RequestHandler.error("Erreur invitation : " + e.getMessage());
        }
    }
}