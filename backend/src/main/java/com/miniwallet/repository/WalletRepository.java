package com.miniwallet.repository;

import com.miniwallet.entity.Wallet;
import com.miniwallet.entity.enums.WalletStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    @Query("SELECT w FROM Wallet w JOIN FETCH w.user WHERE w.user.id = :userId")
    Optional<Wallet> findByUserIdWithUser(@Param("userId") Long userId);

    @Query("SELECT w FROM Wallet w JOIN FETCH w.user WHERE w.id = :walletId")
    Optional<Wallet> findByIdWithUser(@Param("walletId") Long walletId);

    @Query("SELECT w FROM Wallet w JOIN FETCH w.user WHERE w.walletNumber = :walletNumber")
    Optional<Wallet> findByWalletNumberWithUser(@Param("walletNumber") String walletNumber);

    Optional<Wallet> findByIsPlatformWalletTrue();

    boolean existsByWalletNumber(String walletNumber);

    long countByStatus(WalletStatus status);

    @Query("SELECT w FROM Wallet w JOIN FETCH w.user")
    List<Wallet> findAllWithUsers();
}
