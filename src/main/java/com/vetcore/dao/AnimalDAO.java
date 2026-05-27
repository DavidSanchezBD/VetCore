package com.vetcore.dao;

import com.vetcore.model.Animal;
import com.vetcore.util.ConexaoBD;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AnimalDAO {

    public boolean inserir(Animal animal) {
        String sql = "INSERT INTO animal (nome, especie, raca, peso, data_nascimento, tutor_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, animal.getNome());
            stmt.setString(2, animal.getEspecie());
            stmt.setString(3, animal.getRaca());
            stmt.setDouble(4, animal.getPeso());
            stmt.setDate(5, animal.getDataNascimento());
            stmt.setInt(6, animal.getTutorId());

            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("Erro ao inserir animal: " + e.getMessage());
            return false;
        }
    }

    public boolean alterar(Animal animal) {
        String sql = "UPDATE animal SET nome = ?, especie = ?, raca = ?, peso = ?, data_nascimento = ? WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, animal.getNome());
            stmt.setString(2, animal.getEspecie());
            stmt.setString(3, animal.getRaca());
            stmt.setDouble(4, animal.getPeso());
            stmt.setDate(5, animal.getDataNascimento());
            stmt.setInt(6, animal.getId());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao alterar animal: " + e.getMessage());
            return false;
        }
    }

    public boolean excluir(int id) {
        String sql = "DELETE FROM animal WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erro ao excluir animal: " + e.getMessage());
            return false;
        }
    }

    public Animal buscarPorId(int id) {
        String sql = "SELECT * FROM animal WHERE id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next())
                return montarAnimal(rs);
        } catch (SQLException e) {
            System.err.println("Erro ao buscar animal: " + e.getMessage());
        }
        return null;
    }

    public List<Animal> buscarPorTutor(int tutorId) {
        List<Animal> animais = new ArrayList<>();
        String sql = "SELECT * FROM animal WHERE tutor_id = ?";
        try (Connection conn = ConexaoBD.getConexao();
                PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tutorId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next())
                animais.add(montarAnimal(rs));
        } catch (SQLException e) {
            System.err.println("Erro ao buscar animais: " + e.getMessage());
        }
        return animais;
    }

    private Animal montarAnimal(ResultSet rs) throws SQLException {
        Animal a = new Animal();
        a.setId(rs.getInt("id"));
        a.setNome(rs.getString("nome"));
        a.setEspecie(rs.getString("especie"));
        a.setRaca(rs.getString("raca"));
        a.setPeso(rs.getDouble("peso"));
        a.setDataNascimento(rs.getDate("data_nascimento"));
        a.setTutorId(rs.getInt("tutor_id"));
        return a;
    }
}