package com.rahul.gamex.entity;

import java.time.LocalDateTime;

import com.rahul.gamex.model.PlayerInfo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@Entity
@Table(name = "players_data")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String pId;

    @Column(nullable = false, unique = true)
    private String pName;

    @Column(nullable = false)
    private String pPwd;

    private int pCoins = 100;

    private LocalDateTime lastLogin;

    private LocalDateTime createdAt = LocalDateTime.now();
    
    public PlayerInfo toPlayerInfo() {
        return new PlayerInfo(pName, pId, pCoins);
    }

    
}