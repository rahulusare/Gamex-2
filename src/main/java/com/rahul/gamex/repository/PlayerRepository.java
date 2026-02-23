package com.rahul.gamex.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.rahul.gamex.entity.Player;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    Optional<Player> findByPName(String pName);
    Optional<Player> findBypId(String pId);  

}