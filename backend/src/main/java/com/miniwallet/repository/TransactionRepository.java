package com.miniwallet.repository;

import com.miniwallet.entity.Transaction;
import com.miniwallet.entity.enums.TransactionStatus;
import com.miniwallet.entity.enums.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.senderWallet sw
            LEFT JOIN FETCH sw.user
            JOIN FETCH t.receiverWallet rw
            JOIN FETCH rw.user
            JOIN FETCH t.attributedUser
            WHERE t.id = :id
            """)
    Optional<Transaction> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.senderWallet sw
            LEFT JOIN FETCH sw.user
            JOIN FETCH t.receiverWallet rw
            JOIN FETCH rw.user
            JOIN FETCH t.attributedUser
            WHERE sw.id = :walletId OR rw.id = :walletId
            ORDER BY t.createdAt DESC, t.id DESC
            """)
    List<Transaction> findAllForWallet(@Param("walletId") Long walletId);

    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.senderWallet sw
            LEFT JOIN FETCH sw.user
            JOIN FETCH t.receiverWallet rw
            JOIN FETCH rw.user
            JOIN FETCH t.attributedUser
            ORDER BY t.createdAt DESC, t.id DESC
            """)
    List<Transaction> findAllWithDetailsDesc();

    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.senderWallet sw
            LEFT JOIN FETCH sw.user
            JOIN FETCH t.receiverWallet rw
            JOIN FETCH rw.user
            JOIN FETCH t.attributedUser
            WHERE t.type = :type
            ORDER BY t.createdAt DESC, t.id DESC
            """)
    List<Transaction> findByTypeWithDetailsDesc(@Param("type") TransactionType type);

    long countByStatus(TransactionStatus status);

    long countByTypeAndStatus(TransactionType type, TransactionStatus status);
}
