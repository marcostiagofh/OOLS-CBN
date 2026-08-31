#! /usr/bin/env python

import sys
import os
import numpy as np

num_datasets = 7

projects = [   "CBN", "DSN", "SN", "OOLS(CBN)", "OOLS(DSN)", "OOLS(SN)"] 

datasets = ["bursty-0.4-1", "facebookDS", "hpcDS-exact_boxlib_cns_nospec_large", "normalDS-0.2", "pfabDS-trace_0_5", "skewed-1-0.4", "tor"]

numberOfNodes = [128, 367, 1024, 1024, 144, 128, 128] 

switchSize = [16, 46, 128, 16, 18, 16, 16] #[64, 184, 512, 256, 72, 64, 64] #

numberOfSimulations = 1

mu = 1

#x = [0.2, 0.4, 0.8, 1]
#y = [0.2, 0.4, 0.8, 1]
x = [0.4]
y = [1]

abbr: dict[str, str] = {
    "CBN": "CBOpticalNet-master",
    "CBNHL": "CBOpticalNet",
    "CBNHL2H": "CBOpticalNet-2H",
    "OOLS(CBN)": "CBOpticalNet-2H-LRU",
    "DSN": "SemiDisplayOpticNet-master",
    "DSNHL" : "SemiDisplayOpticNet",
    "DSNHL2H" : "SemiDisplayOpticNet-2H",
    "DSNHL2HLFU" : "SemiDisplayOpticNet-2H-LFU",
    "OOLS(DSN)" : "SemiDisplayOpticNet-2H-LRU",
    "DSNHLLFU" : "SemiDisplayOpticNet-LFU",
    "DSNHLLRU" : "SemiDisplayOpticNet-LRU",
    "DSNHLAP": "SemiDisplayOpticNet-AP",
    "SN": "SemiDisplayOpticNet-master",
    "OOLS(SN)": "SemiDisplayOpticNet-2H-LRU"
}

fullProject: dict[str, str] = {
    "CBN": "cbOptNet",
    "CBNHL": "cbOptNet",
    "CBNHL2H": "cbOptNet",
    "OOLS(CBN)" : "cbOptNet",
    "DSN": "semiDisplayOpticNet",
    "DSNHL" : "semiDisplayOpticNetHL",
    "DSNHL2H" : "semiDisplayOpticNetHL",
    "DSNHL2HLFU" : "semiDisplayOpticNetHL",
    "OOLS(DSN)" : "semiDisplayOpticNetHL",
    "DSNHLLFU" : "semiDisplayOpticNetHL",
    "DSNHLLRU" : "semiDisplayOpticNetHL",
    "DSNHLAP": "semiDisplayOpticNetHLAP",
    "SN": "SplayOpticNet",
    "OOLS(SN)": "SplayOpticNetHL"
}

#input_dir = "../../../Data/bursty"

for i in [0,5,6]: #1,2,4, #range(num_datasets)
    output_file = f"./csv_data/{datasets[i]}/throughput.csv"
    pr_file = open(output_file, "w")
    pr_file.write("project,size,value\n")
    for project in projects:
        n = numberOfNodes[i]
        if "CBN" in project:
            cluster_path = "../{}/logs/output/{}/{}_{}/{}/mirrored/{}/{}/throughput.csv".format(abbr[project], datasets[i], fullProject[project], n, switchSize[i], mu, numberOfSimulations)
        else:
            cluster_path = "../{}/logs/output/{}/{}_{}/{}/{}/{}/throughput.csv".format(abbr[project], datasets[i], fullProject[project], n, switchSize[i], mu, numberOfSimulations)
        
        with open(cluster_path) as f:
            content = f.readlines()
        
        num_rounds = int(content[-1].split(',')[1])
        print(num_rounds)
        requests_by_round = np.zeros(num_rounds+1)
        #content = [int(x.strip()) for x in content]
        
        for line in content[1:]:
            num_round = int(line.split(',')[1])
            for _ in range(int(line.split(',')[2])):
                pr_file.write("{},{},{}\n".format(project, n, num_round))
    
    pr_file.close()