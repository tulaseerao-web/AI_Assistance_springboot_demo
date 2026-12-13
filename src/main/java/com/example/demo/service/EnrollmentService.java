package com.example.demo.service;

import com.example.demo.*;
import org.springframework.stereotype.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EnrollmentService {
	@Autowired
	private  CourseOfferingRepository offeringRepository;
	@Autowired
	private  WaitlistRepository waitlistRepository;
	@Autowired
    private  EnrollmentRepository repository;
	@Autowired
	private PrerequisiteService prerequisiteService'
	private static String PROMOTED = "PROMOTED";
	private static String WAITING = "WAITING";
    @Transactional
    public EnrollmentResult enroll(
            Long offeringId, Long learnerId) {

        CourseOffering offering =
                offeringRepository.findByIdForUpdate(offeringId)
                        .orElseThrow(() ->
                            new OfferingNotFoundException());

        if (enrollmentRepository
                .existsByOfferingIdAndLearnerId(
                        offeringId, learnerId)) {
            return EnrollmentResult.ALREADY_ENROLLED;
        }

        if (waitlistRepository
                .existsByOfferingIdAndLearnerIdAndStatus(
                        offeringId, learnerId, WAITING)) {
            return EnrollmentResult.ALREADY_WAITLISTED;
        }

        if (!prerequisiteService.isEligible(learnerId, offeringId)) {
            return EnrollmentResult.PREREQUISITE_FAILED;
        }

        long enrolledCount =
                enrollmentRepository.countByOfferingId(offeringId);

        if (enrolledCount < offering.getCapacity()) {
            enrollmentRepository.save(
                    new Enrollment(offeringId, learnerId));

            return EnrollmentResult.ENROLLED;
        }

        waitlistRepository.save(
                createWaitlistEntry(offeringId, learnerId));

        return EnrollmentResult.WAITLISTED;
    }
    
    @Transactional
    public EnrollmentResult drop(
            Long offeringId, Long learnerId) {

        CourseOffering offering =
                offeringRepository.findByIdForUpdate(offeringId)
                        .orElseThrow(() ->
                            new OfferingNotFoundException());

        Optional<Enrollment> enrollment =
                enrollmentRepository
                        .findByOfferingIdAndLearnerId(
                                offeringId, learnerId);

        if (enrollment.isEmpty()) {
            return EnrollmentResult.NOT_ENROLLED;
        }

        enrollmentRepository.delete(enrollment.get());

        promoteNextEligibleLearner(offeringId);

        return EnrollmentResult.DROPPED;
    }


   
    private void promoteNextEligibleLearner(
            Long offeringId) {

        List<WaitlistEntry> waitingList =
                waitlistRepository
                        .findByOfferingIdAndStatusOrderByQueuePositionAsc(
                                offeringId, 	);

        for (WaitlistEntry entry : waitingList) {

            boolean eligible =
                    prerequisiteService.isEligible(
                            entry.getLearnerId(), offeringId);

            if (!eligible) {
                continue;
            }

            enrollmentRepository.save(
                    new Enrollment(
                            offeringId,
                            entry.getLearnerId()));

            entry.setStatus(PROMOTED);
            waitlistRepository.save(entry);

            return;
        }
    }

}
