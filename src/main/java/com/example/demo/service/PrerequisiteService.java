package com.example.demo.service;

import org.springframework.stereotype.Service;


import java.util.List;

@Service
public class PrerequisiteService {

   public boolean isEligible(
           Long offeringId, Long learnerId){
	   
	   if(offeringId ==  null || learnerId ==  null)
		   return false;
	   return true;
   }
}
