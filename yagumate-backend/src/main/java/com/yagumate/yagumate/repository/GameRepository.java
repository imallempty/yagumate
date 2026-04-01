package com.yagumate.yagumate.repository;

import com.yagumate.yagumate.entity.Game;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;

public interface GameRepository extends JpaRepository<Game, Long> {
    void deleteByDateGreaterThanEqual(LocalDate date);

}

