/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package edu.unisa.telerehab.repository;

import edu.unisa.telerehab.model.TherapyProtocol;
import java.util.List;

/**
 * Defines the operations for storing and retrieving therapy protocols.
 * @author alisiaromano
 */

public interface ProtocolRepository {
    void add(TherapyProtocol protocol);

    List<TherapyProtocol> findAll();

    boolean remove(TherapyProtocol protocol);
    
}
