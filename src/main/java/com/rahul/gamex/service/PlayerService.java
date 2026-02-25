package com.rahul.gamex.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rahul.gamex.entity.Player;
import com.rahul.gamex.model.PlayerInfo;
import com.rahul.gamex.repository.PlayerRepository;

@Service
public class PlayerService {

	private final PlayerRepository repository;

	public PlayerService(PlayerRepository repository) {
	    this.repository = repository;
	}
	
	public PlayerInfo getPlayerInfo(String playerId) {
	    return repository.findBypId(playerId)
	            .map(Player::toPlayerInfo)
	            .orElse(null);
	}
	
	// ── Update Coins ──────────────────────────────────────────────────────────────
	public void updateCoins(String playerId, int amount) {
	    repository.findBypId(playerId).ifPresent(player -> {
	        player.setPCoins(player.getPCoins() + amount);
	        repository.save(player);
	    });
	}

    // REGISTER
    public String register(String playerName, String password) {

        // Check space
        if(playerName.contains(" ") || password.contains(" ")) { 
            return "playername and Password should not contain spaces!";
        }

        if(repository.findBypName(playerName).isPresent()) {
            return "playername already exists!";
        }

        Player player = new Player();
        player.setPName(playerName);
        player.setPPwd(password);

        repository.save(player);

        player.setPId("player_" + player.getId());
        repository.save(player);

        return "Registered Successfully";
    }

    // LOGIN
    public Player loginAndReturnPlayer(String playername, String password) {

        Optional<Player> optional = repository.findBypName(playername);

        if(optional.isPresent()) {

            Player player = optional.get();
 
            if(player.getPPwd().equals(password)) {

                player.setLastLogin(LocalDateTime.now());
                repository.save(player);

                return player;   // ✅ return full object
            }
        }

        return null;   // ❌ login failed
    }
}