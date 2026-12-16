/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.repository;

import edu.unisa.telerehab.model.TherapyProtocol;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores therapy protocols in memory.
 * @author alisiaromano
 */
public class InMemoryProtocolRepository implements ProtocolRepository {
    private final List<TherapyProtocol> protocols = new ArrayList<>();

    @Override
    public void add(TherapyProtocol protocol) {
        protocols.add(protocol);
    }

    @Override
    public List<TherapyProtocol> findAll() {
        return new ArrayList<>(protocols);
    }

    @Override
    public boolean remove(TherapyProtocol protocol) {
        return protocols.remove(protocol);
    }
}
