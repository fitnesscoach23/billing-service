package com.coach.billing.service;

import com.coach.billing.dto.CreateSubscriptionRequest;
import com.coach.billing.dto.SubscriptionResponse;
import com.coach.billing.entity.Subscription;
import com.coach.billing.entity.SubscriptionStatus;
import com.coach.billing.repository.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final SubscriptionRepository repo;

    public UUID create(String coachEmail, CreateSubscriptionRequest req) {
        Subscription sub = Subscription.builder()
                .memberId(req.memberId())
                .coachEmail(coachEmail)
                .startDate(req.startDate())
                .endDate(req.endDate())
                .status(SubscriptionStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();

        repo.save(sub);
        return sub.getId();
    }

    public List<SubscriptionResponse> list(String coachEmail, UUID memberId) {
        return repo.findByMemberIdOrderByStartDateDesc(memberId)
                .stream()
                .filter(s -> s.getCoachEmail().equals(coachEmail))
                .map(s -> new SubscriptionResponse(
                        s.getId(),
                        s.getMemberId(),
                        s.getStartDate(),
                        s.getEndDate(),
                        s.getStatus().name()
                )).toList();
    }

    /**
     * Activates a new subscription or extends the latest active subscription by 1 month.
     * If no active subscription exists, create a new subscription.
     */
    public Subscription activateOrExtendSubscription(String coachEmail,
                                                     UUID memberId,
                                                     LocalDate startDate,
                                                     LocalDate endDate) {

        // Fetch subscriptions sorted by end date desc
        List<Subscription> list = repo.findByMemberIdAndCoachEmailOrderByEndDateDesc(memberId, coachEmail);

        Subscription latest = list.isEmpty() ? null : list.get(0);

        // If latest subscription exists and is still active (endDate >= today)
        if (latest != null
                && latest.getStatus() == SubscriptionStatus.ACTIVE
                && !latest.getEndDate().isBefore(LocalDate.now())) {

            // Extend only end date (add 1 month)
            latest.setEndDate(latest.getEndDate().plusMonths(1));
            repo.save(latest);
            return latest;
        }

        // Otherwise create a new subscription starting now
        Subscription sub = Subscription.builder()
                .memberId(memberId)
                .coachEmail(coachEmail)
                .startDate(startDate)
                .endDate(endDate)
                .status(SubscriptionStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();

        repo.save(sub);
        return sub;
    }

    /**
     * Helper to automatically mark expired subscriptions.
     */
    public void evaluateExpiry() {
        List<Subscription> list = repo.findAll();

        for (Subscription sub : list) {
            if (sub.getStatus() == SubscriptionStatus.ACTIVE
                    && sub.getEndDate().isBefore(LocalDate.now())) {
                sub.setStatus(SubscriptionStatus.EXPIRED);
                repo.save(sub);
            }
        }
    }
}
