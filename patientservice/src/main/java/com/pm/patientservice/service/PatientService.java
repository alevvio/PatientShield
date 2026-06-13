package com.pm.patientservice.service;

import com.pm.patientservice.exception.EmailAlreadyExistsException;
import com.pm.patientservice.exception.GlobalExceptionHandler;
import com.pm.patientservice.exception.PatientNotFoundException;
import com.pm.patientservice.grpc.BillingServiceGrpcClient;
import com.pm.patientservice.kafka.KafkaProducer;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.pm.patientservice.dto.PatientRequestDto;
import com.pm.patientservice.dto.PatientResponseDto;
import com.pm.patientservice.mappers.PatientMapper;
import com.pm.patientservice.model.Patient;
import com.pm.patientservice.repository.PatientRepository;

@Service
public class PatientService {
    private final GlobalExceptionHandler globalExceptionHandler;
    private PatientRepository patientRepository;
    private final BillingServiceGrpcClient billingServiceGrpcClient;
    private static final Logger log = LoggerFactory.getLogger(PatientService.class);
    private final KafkaProducer kafkaProducer;


    public PatientService(PatientRepository patientRepository, GlobalExceptionHandler globalExceptionHandler, BillingServiceGrpcClient billingServiceGrpcClient, KafkaProducer kafkaProducer){
        this.patientRepository = patientRepository;
        this.globalExceptionHandler = globalExceptionHandler;
        this.billingServiceGrpcClient = billingServiceGrpcClient;
        this.kafkaProducer = kafkaProducer;
    }

    public List<PatientResponseDto> getPatients() {
        List<Patient> patients = patientRepository.findAll();

        List<PatientResponseDto> patientResponseDtos = patients.stream().map(PatientMapper::toDto).toList();

        return patientResponseDtos;
    }

    public PatientResponseDto createPatient(PatientRequestDto patientRequestDto) {
        //BusinessLogic Validations
            //the EmailAddress must be unique
            if(patientRepository.existsByEmail(patientRequestDto.getEmail())) {
                throw new EmailAlreadyExistsException("A patient with this email already exists"
                + patientRequestDto.getEmail());
            }

        Patient newPatient = patientRepository.save(PatientMapper.toModel(patientRequestDto));

        billingServiceGrpcClient.createBillingAccount(newPatient.getId().toString(), newPatient.getName().toString(), newPatient.getEmail());
        log.info("Callnig");

        kafkaProducer.sendEvent(newPatient);
        
        return PatientMapper.toDto(newPatient);
    }

    public PatientResponseDto updatePatient(UUID id, PatientRequestDto patientRequestDto) {
        Patient patient = patientRepository.findById(id).orElseThrow(
            () -> new PatientNotFoundException("Patient not found with ID: ", id));
        
        //BusinessLogic Validations
            //the EmailAddress must be unique
            if(patientRepository.existsByEmailAndIdNot(patientRequestDto.getEmail(), id)) {
                throw new EmailAlreadyExistsException("A patient with this email already exists"
                + patientRequestDto.getEmail());
            }

        patient.setName(patientRequestDto.getName());
        patient.setEmail(patientRequestDto.getEmail());
        patient.setAddress(patientRequestDto.getAddress());
        patient.setDateOfBirth(LocalDate.parse(patientRequestDto.getDateOfBirth()));

        Patient updatedPatient = patientRepository.save(patient);

        return PatientMapper.toDto(updatedPatient);
    }

    public void deletePatient(UUID id) {
        patientRepository.deleteById(id);
    }    
}
