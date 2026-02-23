package com.rahul.gamex.entity;

import java.time.LocalDateTime;

import com.rahul.gamex.model.PlayerInfo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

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

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getpId() {
		return pId;
	}

	public void setpId(String pId) {
		this.pId = pId;
	}

	public String getpName() {
		return pName;
	}

	public void setpName(String pName) {
		this.pName = pName;
	}

	public String getpPwd() {
		return pPwd;
	}

	public void setpPwd(String pPwd) {
		this.pPwd = pPwd;
	}

	public int getpCoins() {
		return pCoins;
	}

	public void setpCoins(int pCoins) {
		this.pCoins = pCoins;
	}

	public LocalDateTime getLastLogin() {
		return lastLogin;
	}

	public void setLastLogin(LocalDateTime lastLogin) {
		this.lastLogin = lastLogin;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

    
}